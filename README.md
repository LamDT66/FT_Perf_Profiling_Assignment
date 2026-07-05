# Perf Profiling Assignment - Spring Boot/JPA

Project demo cho assignment Performance Profiling trong Java/Spring Boot.

## Nội dung

Project cố tình tạo ra và sau đó sửa 2 vấn đề hiệu năng phổ biến:

1. **N+1 Query Problem** khi lấy `Author` kèm danh sách `Book`.
2. **Thiếu index** trên cột thường dùng để join/filter: `book.author_id`, `book.publication_year`.

## API test

API gây N+1:

```http
GET http://localhost:8080/api/authors/bad
```

API đã tối ưu bằng JOIN FETCH:

```http
GET http://localhost:8080/api/authors/good
```

API filter book theo author_id:

```http
GET http://localhost:8080/api/books/by-author/1
```

API filter book theo publication_year:

```http
GET http://localhost:8080/api/books/by-year/2010
```

## Xem report

Nội dung phân tích assignment nằm trong file:

```text
REPORT.md
```
