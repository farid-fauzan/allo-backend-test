package com.farid.alloexpense.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Allo Bank - Shared Expense Manager")
                        .description("REST API untuk mengelola pengeluaran bersama dan menghitung settlement utang-piutang antar anggota grup.")
                        .version("1.0.0"));
    }
}
