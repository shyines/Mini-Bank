package ro.axonsoft.eval.minibank.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ro.axonsoft.eval.minibank.dto.TransferRequest;
import ro.axonsoft.eval.minibank.dto.TransferResponse;
import ro.axonsoft.eval.minibank.mapper.AccountMapper;
import ro.axonsoft.eval.minibank.model.Transfer;
import ro.axonsoft.eval.minibank.service.TransferService;

import java.time.OffsetDateTime;

/**
 * Controller for managing transfers.
 */
@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;
    private final AccountMapper accountMapper;

    /**
     * POST /api/transfers: Create a transfer between two accounts.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransferResponse createTransfer(@RequestBody @Valid TransferRequest request) {
        Transfer transfer = transferService.createTransfer(
                request.sourceIban(),
                request.targetIban(),
                request.amount(),
                request.idempotencyKey()
        );
        return accountMapper.toTransferResponse(transfer);
    }

    /**
     * GET /api/transfers/{transferId}: Retrieve a single transfer by its ID.
     */
    @GetMapping("/{transferId}")
    public TransferResponse getTransfer(@PathVariable Long transferId) {
        Transfer transfer = transferService.getTransfer(transferId);
        return accountMapper.toTransferResponse(transfer);
    }

    /**
     * GET /api/transfers: List transfers with optional filters and pagination.
     */
    @GetMapping
    public Page<TransferResponse> listTransfers(
            @RequestParam(required = false) String iban,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime toDate,
            Pageable pageable) {
        return transferService.listTransfers(iban, fromDate, toDate, pageable).map(accountMapper::toTransferResponse);
    }
}
