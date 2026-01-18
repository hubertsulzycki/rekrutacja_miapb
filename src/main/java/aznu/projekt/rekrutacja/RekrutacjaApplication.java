package aznu.projekt.rekrutacja;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import io.camunda.client.annotation.Deployment;

@Deployment(resources = {
        "classpath*:*.bpmn",
        "classpath*:*.form",
        "classpath*:*.dmn"
})
@SpringBootApplication
public class RekrutacjaApplication {

    public static void main(String[] args) {
        SpringApplication.run(RekrutacjaApplication.class, args);
    }

}
