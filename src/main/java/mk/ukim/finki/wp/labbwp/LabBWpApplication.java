package mk.ukim.finki.wp.labbwp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.server.servlet.context.ServletComponentScan;


@SpringBootApplication
@ServletComponentScan
public class LabBWpApplication {

    public static void main(String[] args) {
        SpringApplication.run(LabBWpApplication.class, args);
    }

}
