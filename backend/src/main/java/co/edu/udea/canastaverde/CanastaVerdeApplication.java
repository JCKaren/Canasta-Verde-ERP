package co.edu.udea.canastaverde;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CanastaVerdeApplication {

    public static void main(String[] args) {
        SpringApplication.run(CanastaVerdeApplication.class, args);
    }
}
