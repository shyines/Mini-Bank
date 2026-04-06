package ro.axonsoft.eval.minibank.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("CHECKING")
@Getter
@Setter
@NoArgsConstructor
public class CheckingAccount extends Account {

    public CheckingAccount(String userName, String iban, String currency) {
        super(userName, iban, currency);
    }

    @Override
    public AccountType getAccountType() {
        return AccountType.CHECKING;
    }
}
