package pl.sgorski.nethelt.webapi.benchmark;

import org.springframework.context.ConfigurableApplicationContext;

record App(String variant, ConfigurableApplicationContext context, String baseUrl) {}
