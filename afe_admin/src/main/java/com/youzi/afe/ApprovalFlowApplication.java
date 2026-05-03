package com.youzi.afe;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@MapperScan("com.youzi.afe.mysql.mapper")
@SpringBootApplication
public class ApprovalFlowApplication {

	public static void main(String[] args) {
		SpringApplication.run(ApprovalFlowApplication.class, args);
	}

}
