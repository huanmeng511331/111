package main

import (
	"context"
	"database/sql"
	"errors"
	"log/slog"
	"net/http"
	"os"
	"os/signal"
	"syscall"
	"time"

	_ "github.com/go-sql-driver/mysql"

	"todo-service/internal/auth"
	"todo-service/internal/feature"
	"todo-service/internal/handler"
	"todo-service/internal/metrics"
	"todo-service/internal/ratelimit"
	"todo-service/internal/repository"
	"todo-service/internal/service"
)

// 服务端运行时参数。
const (
	defaultAddr        = ":8080"
	readHeaderTimeout  = 5 * time.Second
	readTimeout        = 10 * time.Second
	writeTimeout       = 10 * time.Second
	idleTimeout        = 60 * time.Second
	shutdownTimeout    = 10 * time.Second
	rateLimitPerSecond = 10
	rateLimitBurst     = 10
)

func main() {
	dsn := os.Getenv("TODO_DB_DSN")
	if dsn == "" {
		slog.Error("TODO_DB_DSN is required")
		os.Exit(1)
	}
	db, err := sql.Open("mysql", dsn)
	if err != nil {
		slog.Error("open mysql failed", "err", err.Error())
		os.Exit(1)
	}
	defer db.Close()
	if err := db.Ping(); err != nil {
		slog.Error("ping mysql failed", "err", err.Error())
		os.Exit(1)
	}

	registry := metrics.New()
	repo := repository.NewMySQLTodoRepository(db)
	svc := service.NewTodoService(repo, registry)
	verifier := auth.NewVerifier(os.Getenv("TODO_AUTH_SECRET"))
	if verifier == nil || os.Getenv("TODO_AUTH_SECRET") == "" {
		slog.Warn("TODO_AUTH_SECRET is empty, all /api/todo/create requests will be rejected as unauthorized")
	}
	limiter := ratelimit.New(rateLimitPerSecond, rateLimitBurst)
	sw := feature.NewSwitch("TODO_FEATURE_ENABLED", os.Getenv("TODO_FEATURE_SWITCH_FILE"))
	h := handler.NewTodoHandler(svc,
		handler.WithAuthVerifier(verifier),
		handler.WithRateLimiter(limiter),
		handler.WithFeatureSwitch(sw),
		handler.WithMetrics(registry),
	)

	mux := http.NewServeMux()
	mux.HandleFunc("/api/todo/create", h.Create)
	mux.Handle("/metrics", registry)

	addr := os.Getenv("TODO_LISTEN_ADDR")
	if addr == "" {
		addr = defaultAddr
	}
	srv := &http.Server{
		Addr:              addr,
		Handler:           mux,
		ReadHeaderTimeout: readHeaderTimeout,
		ReadTimeout:       readTimeout,
		WriteTimeout:      writeTimeout,
		IdleTimeout:       idleTimeout,
	}
	go func() {
		slog.Info("todo-service listening", "addr", addr)
		if err := srv.ListenAndServe(); err != nil && !errors.Is(err, http.ErrServerClosed) {
			slog.Error("server exit", "err", err.Error())
			os.Exit(1)
		}
	}()

	stop := make(chan os.Signal, 1)
	signal.Notify(stop, syscall.SIGINT, syscall.SIGTERM)
	<-stop
	ctx, cancel := context.WithTimeout(context.Background(), shutdownTimeout)
	defer cancel()
	if err := srv.Shutdown(ctx); err != nil {
		slog.Error("graceful shutdown failed", "err", err.Error())
	} else {
		slog.Info("todo-service stopped")
	}
}
