package com.freshmart.payment.controller;

import com.freshmart.payment.dto.CreateAccountDTO;
import com.freshmart.payment.dto.TransferRequestDTO;
import com.freshmart.payment.entity.Account;
import com.freshmart.payment.service.AccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class TransferController {

    private final AccountService accountService;

    @PostMapping("/transfer")
    public Map<String, Object> transfer(@RequestBody TransferRequestDTO dto) {
        log.info("收到转账请求: {} -> {} 金额: {}", dto.getFromAccount(), dto.getToAccount(), dto.getAmount());

        AccountService.TransferResult result =
                accountService.transfer(dto.getFromAccount(), dto.getToAccount(), dto.getAmount());

        Map<String, Object> response = new HashMap<>();
        response.put("code", result.isSuccess() ? 200 : 500);
        response.put("message", result.getMessage());
        response.put("data", result);
        return response;
    }

    @GetMapping
    public Map<String, Object> listAccounts() {
        List<Account> accounts = accountService.list();
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("data", accounts);
        return response;
    }

    @GetMapping("/{accountNo}")
    public Map<String, Object> getAccount(@PathVariable String accountNo) {
        Account account = accountService.getByAccountNo(accountNo);
        Map<String, Object> response = new HashMap<>();
        if (account != null) {
            response.put("code", 200);
            response.put("data", account);
        } else {
            response.put("code", 404);
            response.put("message", "账户不存在: " + accountNo);
        }
        return response;
    }

    @PostMapping
    public Map<String, Object> createAccount(@RequestBody CreateAccountDTO dto) {
        Account account = new Account();
        account.setAccountNo(dto.getAccountNo());
        account.setUsername(dto.getUsername());
        account.setBalance(dto.getBalance() != null ? dto.getBalance() : java.math.BigDecimal.ZERO);
        account.setVersion(0);
        accountService.save(account);

        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "账户创建成功");
        response.put("data", account);
        return response;
    }
}
