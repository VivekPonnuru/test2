package com.progressrail.lts.events.ms.config;

import liquibase.integration.spring.SpringLiquibase;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;

@Configuration
public class PersistenceJpaConfig {
    private Environment env;

    @Autowired
    public PersistenceJpaConfig(@NonNull final Environment env) {
        super();
        this.env = env;
    }
}
