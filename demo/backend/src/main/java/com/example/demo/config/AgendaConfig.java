package com.example.demo.config;

import com.example.demo.entity.CupoFranja;
import com.example.demo.entity.Franja;
import com.example.demo.repository.CupoFranjaRepository;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import java.time.Clock;
import java.time.ZoneId;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;

@Configuration
@EnableConfigurationProperties(LimitesCarga.class)
public class AgendaConfig {
    @Bean
    Clock reloj() {
        return Clock.system(ZoneId.of("America/Santiago"));
    }

    @Bean
    @Profile({"local", "test"})
    CommandLineRunner iniciarCupos(CupoFranjaRepository cupos) {
        return args -> {
            for (Franja franja : Franja.values()) {
                if (!cupos.existsById(franja)) cupos.save(new CupoFranja(franja, 2));
            }
        };
    }
}
