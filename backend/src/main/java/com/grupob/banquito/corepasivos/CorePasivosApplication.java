package com.grupob.banquito.corepasivos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.modulith.Modulithic;

@Modulithic(systemName = "CorePasivos")
@SpringBootApplication
public class CorePasivosApplication {

    public static void main(String[] args) {
        SpringApplication.run(CorePasivosApplication.class, args);
    }
}
