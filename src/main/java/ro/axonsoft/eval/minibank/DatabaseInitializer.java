package ro.axonsoft.eval.minibank;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import ro.axonsoft.eval.minibank.model.CheckingAccount;
import ro.axonsoft.eval.minibank.repository.AccountRepository;

@Component
public class DatabaseInitializer implements CommandLineRunner {

    private final AccountRepository accountRepository;

    public DatabaseInitializer(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        if(!accountRepository.existsByIban("RO49AAAA1B31007593840000")) {
            accountRepository.save(new CheckingAccount("System_Bank", "RO49AAAA1B31007593840000", "RON"));
        }
    }
}
