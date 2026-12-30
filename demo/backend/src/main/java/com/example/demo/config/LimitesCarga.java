package com.example.demo.config;

import com.example.demo.entity.Franja;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

// Supuestos para la demostración. Cada valor se puede ajustar con PVAP_CARGA_<NOMBRE>.
@ConfigurationProperties("pvap.carga")
public record LimitesCarga(@DefaultValue("500") int papel, @DefaultValue("500") int carton,
                           @DefaultValue("300") int plastico, @DefaultValue("200") int aceite,
                           @DefaultValue("100") int quimico, @DefaultValue("100") int otros,
                           @DefaultValue("800") int manana, @DefaultValue("800") int tarde) {
    public LimitesCarga {
        if (List.of(papel, carton, plastico, aceite, quimico, otros, manana, tarde)
                .stream().anyMatch(kg -> kg < 1 || kg > 100000)) {
            throw new IllegalArgumentException("Configura límites de carga entre 1 y 100000 kg");
        }
    }

    public BigDecimal porMaterial(String material) {
        return BigDecimal.valueOf(switch (material.trim().toLowerCase(Locale.ROOT)) {
            case "papel" -> papel;
            case "cartón", "carton" -> carton;
            case "plástico", "plastico" -> plastico;
            case "aceite" -> aceite;
            case "químico", "quimico", "químicos", "quimicos" -> quimico;
            default -> otros;
        });
    }

    public BigDecimal porTurno(Franja franja) {
        return BigDecimal.valueOf(franja == Franja.MANANA ? manana : tarde);
    }
}
