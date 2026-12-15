package com.syw.bookseat;

import org.springframework.boot.SpringApplication;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.syw.bookseat.mapper")
public class BookSeatApplication {

    public static void main(String[] args) {
        SpringApplication.run(BookSeatApplication.class, args);
    }

}
