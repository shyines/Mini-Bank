package ro.axonsoft.eval.minibank.mapper;

import org.mapstruct.Mapper;
import ro.axonsoft.eval.minibank.dto.AccountResponse;
import ro.axonsoft.eval.minibank.dto.TransactionResponse;
import ro.axonsoft.eval.minibank.dto.TransferResponse;
import ro.axonsoft.eval.minibank.model.Account;
import ro.axonsoft.eval.minibank.model.Transaction;
import ro.axonsoft.eval.minibank.model.Transfer;

/**
 * MapStruct mapper for converting Domain Entities to DTOs.
 * componentModel = "spring" allows these mappers to be injected via @Autowired.
 */
@Mapper(componentModel = "spring")
public interface AccountMapper {

    /**
     * Maps an Account entity to an AccountResponse DTO.
     * Works with inheritance (CheckingAccount, SavingsAccount) automatically.
     */
    AccountResponse toAccountResponse(Account account);

    /**
     * Maps a Transaction entity to a TransactionResponse DTO.
     */
    TransactionResponse toTransactionResponse(Transaction transaction);

    /**
     * Maps a Transfer entity to a TransferResponse DTO.
     */
    TransferResponse toTransferResponse(Transfer transfer);
}
