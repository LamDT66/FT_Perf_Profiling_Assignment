# Java Performance Profiling Report

## 1. Tổng quan

Assignment này phân tích hiệu năng của một ứng dụng Spring Boot sử dụng JPA/Hibernate với hai entity chính:

- `Author`
- `Book`

Quan hệ dữ liệu:

- Một `Author` có nhiều `Book`.
- Một `Book` thuộc về một `Author`.

Mục tiêu của assignment:

- Xác định ít nhất 2 điểm nghẽn hiệu năng.
- Giải thích cách phát hiện vấn đề.
- Áp dụng giải pháp tối ưu.
- So sánh trước và sau khi tối ưu.

Trong project này, em tập trung vào 2 vấn đề chính:

1. N+1 Query Problem khi lấy danh sách author kèm book.
2. Thiếu index trên các cột thường dùng để join/filter.

---

## 2. Mô hình dữ liệu

### 2.1. Entity Author

`Author` đại diện cho tác giả.

Mỗi author có thể có nhiều book:

```java
@OneToMany(mappedBy = "author", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
private List<Book> books = new ArrayList<>();
```

Em giữ `FetchType.LAZY` vì không phải API nào lấy author cũng cần lấy danh sách book.

### 2.2. Entity Book

`Book` đại diện cho sách.

Mỗi book thuộc về một author:

```java
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "author_id")
private Author author;
```

Em cũng giữ `FetchType.LAZY` ở phía `ManyToOne` để tránh load author khi chỉ cần dữ liệu book.

---

## 3. Profiling setup

Để tìm vấn đề hiệu năng, em bật SQL log trong `application.properties`:

```properties
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
logging.level.org.hibernate.SQL=DEBUG
logging.level.org.hibernate.orm.jdbc.bind=TRACE
spring.jpa.properties.hibernate.generate_statistics=true
logging.level.org.hibernate.stat=DEBUG
```

Mục đích:

- Xem Hibernate sinh ra những câu SQL nào.
- Kiểm tra số lượng query khi gọi API.
- Phát hiện query bị lặp lại.
- Quan sát thời gian thực thi API bằng `StopWatch`.

Ngoài ra, em tạo dữ liệu mẫu:

- 100 authors.
- Mỗi author có 10 books.
- Tổng cộng 1000 books.

Dữ liệu này đủ để nhìn thấy sự khác biệt giữa code chưa tối ưu và đã tối ưu.

---

## 4. Vấn đề 1: N+1 Query Problem

### 4.1. Mô tả vấn đề

API chưa tối ưu là:

```http
GET /api/authors/bad
```

Service ban đầu gọi:

```java
List<Author> authors = authorRepository.findAll();
```

Sau đó mapping sang DTO và truy cập:

```java
author.getBooks()
```

Vì `books` đang là `FetchType.LAZY`, Hibernate chưa lấy books ở query đầu tiên. Khi code gọi `author.getBooks()`, Hibernate mới chạy query để lấy books cho author đó.

Nếu có 100 authors, luồng query sẽ là:

- 1 query lấy danh sách authors.
- 100 query lấy books cho từng author.

Tổng cộng khoảng 101 queries.

Đây là N+1 Query Problem.

### 4.2. Cách xác định

Sau khi gọi:

```http
GET /api/authors/bad
```

SQL log xuất hiện một query lấy author:

```sql
select
    a1_0.id,
    a1_0.name
from
    author a1_0
```

Sau đó query lấy book theo `author_id` bị lặp lại nhiều lần:

```sql
select
    b1_0.author_id,
    b1_0.id,
    b1_0.publication_year,
    b1_0.title
from
    book b1_0
where
    b1_0.author_id=?
```

Việc một query tương tự bị lặp lại theo số lượng author là dấu hiệu rõ ràng của N+1.

### 4.3. Giải pháp áp dụng

Tôi thêm method tối ưu trong `AuthorRepository`:

```java
@Query("""
        SELECT DISTINCT a
        FROM Author a
        LEFT JOIN FETCH a.books
        """)
List<Author> findAllWithBooks();
```

Ý nghĩa:

- `LEFT JOIN FETCH a.books`: lấy author và books trong cùng một query.
- `DISTINCT`: tránh duplicate author trong result list khi một author có nhiều books.

Service tối ưu gọi:

```java
List<Author> authors = authorRepository.findAllWithBooks();
```

API đã tối ưu:

```http
GET /api/authors/good
```

### 4.4. Kết quả sau khi sửa

Sau khi dùng `JOIN FETCH`, Hibernate chỉ cần một query chính để lấy author và book:

```sql
select distinct
    a1_0.id,
    b1_0.author_id,
    b1_0.id,
    b1_0.publication_year,
    b1_0.title,
    a1_0.name
from
    author a1_0
left join
    book b1_0
        on a1_0.id=b1_0.author_id
```

So sánh:

| Tiêu chí | Trước tối ưu | Sau tối ưu |
|---|---:|---:|
| Query lấy authors | 1 | 1 |
| Query lấy books | 100 | 0 query phụ |
| Tổng số query | Khoảng 101 | Khoảng 1 |
| Round-trip đến database | Nhiều | Ít |

---

## 5. Vấn đề 2: Thiếu index trên cột dùng để join/filter

### 5.1. Mô tả vấn đề

Bảng `book` có cột `author_id` dùng để liên kết với bảng `author`.

Cột này thường xuất hiện trong các query như:

```sql
select *
from book
where author_id = ?;
```

Hoặc khi join:

```sql
select *
from author a
join book b on a.id = b.author_id;
```

Nếu bảng `book` có nhiều dữ liệu nhưng `author_id` không có index, database có thể phải scan nhiều row để tìm book thuộc một author cụ thể.

Ngoài ra, trong project có API filter theo năm xuất bản:

```http
GET /api/books/by-year/{publicationYear}
```

Vì vậy, nếu thường xuyên filter theo `publication_year`, cột này cũng nên có index.

### 5.2. Cách xác định

Có thể kiểm tra bằng `EXPLAIN` trong database.

Với H2 Console, có thể chạy:

```sql
EXPLAIN SELECT * FROM book WHERE author_id = 1;
```

Và:

```sql
EXPLAIN SELECT * FROM book WHERE publication_year = 2010;
```

Nếu database dùng index, execution plan sẽ thể hiện index được sử dụng.

### 5.3. Giải pháp áp dụng
 Em thêm index trong entity `Book`:

```java
@Entity
@Table(
        indexes = {
                @Index(name = "idx_book_author_id", columnList = "author_id"),
                @Index(name = "idx_book_publication_year", columnList = "publication_year")
        }
)
public class Book {
    // ...
}
```

Tôi cũng khai báo rõ tên column:

```java
@Column(name = "publication_year")
private int publicationYear;
```

Việc khai báo rõ tên column giúp tránh nhầm lẫn giữa field Java `publicationYear` và column database `publication_year`.

### 5.4. Kết quả sau khi sửa

Sau khi thêm index:

- Query filter theo `author_id` có thể tìm dữ liệu nhanh hơn.
- Query filter theo `publication_year` có thể tìm dữ liệu nhanh hơn.
- Join giữa `author` và `book` có khả năng hiệu quả hơn khi dữ liệu lớn.

---

## 6. Đo thời gian trước và sau tối ưu

Trong service, em dùng `StopWatch` để đo thời gian:

```java
StopWatch stopWatch = new StopWatch();
stopWatch.start();

// business logic

stopWatch.stop();
System.out.println("API execution time: " + stopWatch.getTotalTimeMillis() + " ms");
```

Kết quả thực tế sẽ phụ thuộc vào máy chạy, database, số lượng dữ liệu và lần chạy đầu tiên hay các lần sau.

| API | Mô tả | Thời gian lần 1 | Thời gian lần 2 | Thời gian lần 3 |
|---|---|---:|----------------:|----------------:|
| `/api/authors/bad` | Dính N+1 | 84 ms |           40 ms |           28 ms |
| `/api/authors/good` | Dùng JOIN FETCH | 31 ms |           11 ms |            8 ms |

---
