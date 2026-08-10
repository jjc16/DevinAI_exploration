package com.example.insurance.evrisk;

import com.example.insurance.evrisk.config.EvRiskProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(EvRiskProperties.class)
public class EvRiskModelStubApplication {

    public static void main(String[] args) {
        SpringApplication.run(EvRiskModelStubApplication.class, args);
    }
}
