package ma.enset.banque.beneficiary;

import ma.enset.banque.common.BankErrors;
import ma.enset.banque.common.ProjectionConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@Import({BankErrors.class, ProjectionConfiguration.class})
@SpringBootApplication
public class BeneficiaryApplication {
    public static void main(String[] args) {
        SpringApplication.run(BeneficiaryApplication.class, args);
    }
}
