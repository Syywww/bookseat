package com.syw.bookseat;

import org.springframework.boot.SpringApplication;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.syw.bookseat.mapper")
@EnableScheduling
public class BookSeatApplication {

    public static void main(String[] args) {
        SpringApplication.run(BookSeatApplication.class, args);
    }

}
