package com.freshmart.payment.controller;

import com.freshmart.common.Result;
import com.freshmart.payment.dto.CreateAccountDTO;
import com.freshmart.payment.dto.TransferRequestDTO;
import com.freshmart.payment.entity.Account;
import com.freshmart.payment.service.AccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class TransferController {

    private final AccountService accountService;

    @PostMapping("/transfer")
    public Result<AccountService.TransferResult> transfer(@RequestBody TransferRequestDTO dto) {
        log.info("收到转账请求: {} -> {} 金额: {}", dto.getFromAccount(), dto.getToAccount(), dto.getAmount());
        AccountService.TransferResult result =
                accountService.transfer(dto.getFromAccount(), dto.getToAccount(), dto.getAmount());
        return new Result<>(result.isSuccess() ? 200 : 500, result.getMessage(), result);
    }

    @GetMapping
    public Result<List<Account>> listAccounts() {
        return Result.ok(accountService.list());
    }

    @GetMapping("/{accountNo}")
    public Result<Account> getAccount(@PathVariable String accountNo) {
        Account account = accountService.getByAccountNo(accountNo);
        return account != null ? Result.ok(account) : Result.notFound("账户不存在: " + accountNo);
    }

    @PostMapping
    public Result<Account> createAccount(@RequestBody CreateAccountDTO dto) {
        Account account = new Account();
        account.setAccountNo(dto.getAccountNo());
        account.setUsername(dto.getUsername());
        account.setBalance(dto.getBalance() != null ? dto.getBalance() : java.math.BigDecimal.ZERO);
        account.setVersion(0);
        accountService.save(account);
        return Result.ok("账户创建成功", account);
    }
}
