package com.klef.ms.sdp;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@SpringBootApplication
public class UserServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(UserServiceApplication.class, args);
		System.out.println("UserService is working");
	}
	
//	@Bean
//    CommandLineRunner generatePassword(BCryptPasswordEncoder encoder) {
//        return args -> {
//            System.out.println(
//                "BCrypt Hash = " + encoder.encode("prem@gmail.com")
//            );
//        };

}

