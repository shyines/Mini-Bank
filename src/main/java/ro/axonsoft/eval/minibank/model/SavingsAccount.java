package ro.axonsoft.eval.minibank.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@DiscriminatorValue("SAVINGS")
@Getter
@Setter
@NoArgsConstructor
public class SavingsAccount extends Account {

    public SavingsAccount(String userName, String iban, String currency) {
        super(userName, iban, currency);
    }

    @Column(name = "daily_spent_eur", precision = 19, scale = 2)
    private BigDecimal dailySpentEur = BigDecimal.ZERO;

    @Column(name = "last_transfer_date")
    private LocalDate lastTransferDate;

    @Override
    public AccountType getAccountType() {
        return AccountType.SAVINGS;
    }
}
