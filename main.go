package main

import (
	"database/sql"
	"log"
	"net/http"
	"os"

	_ "github.com/go-sql-driver/mysql"

	"todo-service/internal/handler"
	"todo-service/internal/repository"
	"todo-service/internal/service"
)

func main() {
	dsn := os.Getenv("TODO_DB_DSN")
	if dsn == "" {
		log.Fatal("TODO_DB_DSN is required")
	}
	db, err := sql.Open("mysql", dsn)
	if err != nil {
		log.Fatalf("open mysql failed: %v", err)
	}
	defer db.Close()
	if err := db.Ping(); err != nil {
		log.Fatalf("ping mysql failed: %v", err)
	}

	repo := repository.NewMySQLTodoRepository(db)
	svc := service.NewTodoService(repo)
	h := handler.NewTodoHandler(svc)

	mux := http.NewServeMux()
	mux.HandleFunc("/api/todo/create", h.Create)

	addr := os.Getenv("TODO_LISTEN_ADDR")
	if addr == "" {
		addr = ":8080"
	}
	log.Printf("todo-service listening on %s", addr)
	if err := http.ListenAndServe(addr, mux); err != nil {
		log.Fatalf("server exit: %v", err)
	}
}
