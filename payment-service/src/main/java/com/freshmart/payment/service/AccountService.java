package com.freshmart.payment.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.freshmart.payment.entity.Account;
import com.freshmart.payment.entity.TransferRecord;
import com.freshmart.payment.mapper.AccountMapper;
import com.freshmart.payment.mapper.TransferRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountService extends ServiceImpl<AccountMapper, Account> {

    private final AccountMapper accountMapper;
    private final TransferRecordMapper transferRecordMapper;

    private static final int MAX_RETRY = 3;

    /**
     * 转账 — 高并发场景下使用乐观锁 + 重试机制
     *
     * 流程:
     * 1. 生成转账流水号，记录转账记录（状态=处理中）
     * 2. 扣款方 CAS 扣款（WHERE version = oldVersion）
     * 3. 收款方 CAS 收款
     * 4. 乐观锁冲突时自动重试（最多 3 次）
     *
     * @param fromAccount 付款方账号
     * @param toAccount   收款方账号
     * @param amount      转账金额
     * @return 转账结果
     */
    @Transactional(rollbackFor = Exception.class)
    public TransferResult transfer(String fromAccount, String toAccount, BigDecimal amount) {
        // 1. 生成流水号
        String transferNo = "TFR" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 4);

        // 2. 记录转账流水（状态=处理中）
        TransferRecord record = new TransferRecord();
        record.setTransferNo(transferNo);
        record.setFromAccount(fromAccount);
        record.setToAccount(toAccount);
        record.setAmount(amount);
        record.setStatus(0); // 0=处理中
        transferRecordMapper.insert(record);

        // 3. 乐观锁重试扣款 + 收款
        for (int retry = 0; retry < MAX_RETRY; retry++) {
            try {
                // 读取付款方当前版本号
                Account from = getByAccountNo(fromAccount);
                if (from == null) {
                    return fail(record, "付款方账号不存在: " + fromAccount);
                }
                if (from.getBalance().compareTo(amount) < 0) {
                    return fail(record, "余额不足，当前余额: " + from.getBalance());
                }

                // 读取收款方当前版本号
                Account to = getByAccountNo(toAccount);
                if (to == null) {
                    return fail(record, "收款方账号不存在: " + toAccount);
                }

                // CAS 扣款
                int deductRows = accountMapper.deduct(fromAccount, amount, from.getVersion());
                if (deductRows == 0) {
                    log.warn("扣款版本冲突，重试 {}/{}: from={}", retry + 1, MAX_RETRY, fromAccount);
                    continue; // 乐观锁冲突，重试
                }

                // CAS 收款
                int depositRows = accountMapper.deposit(toAccount, amount, to.getVersion());
                if (depositRows == 0) {
                    // 收款方版本冲突，需要回滚扣款（手动补偿）
                    accountMapper.deposit(fromAccount, amount, from.getVersion() + 1);
                    log.warn("收款版本冲突，已回滚扣款，重试 {}/{}: to={}", retry + 1, MAX_RETRY, toAccount);
                    continue;
                }

                // 4. 更新转账记录为成功
                record.setStatus(1); // 1=成功
                transferRecordMapper.updateById(record);

                log.info("转账成功: {} -> {} 金额: {} 流水号: {}", fromAccount, toAccount, amount, transferNo);
                return TransferResult.success(transferNo, fromAccount, toAccount, amount);

            } catch (Exception e) {
                log.error("转账异常，重试 {}/{}", retry + 1, MAX_RETRY, e);
                if (retry == MAX_RETRY - 1) {
                    return fail(record, "转账异常: " + e.getMessage());
                }
            }
        }

        return fail(record, "转账失败，已达最大重试次数");
    }

    public Account getByAccountNo(String accountNo) {
        return getOne(new LambdaQueryWrapper<Account>().eq(Account::getAccountNo, accountNo));
    }

    private TransferResult fail(TransferRecord record, String msg) {
        record.setStatus(2); // 2=失败
        transferRecordMapper.updateById(record);
        log.warn("转账失败: {}", msg);
        return TransferResult.fail(msg);
    }

    /**
     * 转账结果 DTO
     */
    @lombok.Data
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    public static class TransferResult {
        private boolean success;
        private String transferNo;
        private String fromAccount;
        private String toAccount;
        private BigDecimal amount;
        private String message;

        public static TransferResult success(String no, String from, String to, BigDecimal amount) {
            return new TransferResult(true, no, from, to, amount, "转账成功");
        }

        public static TransferResult fail(String msg) {
            return new TransferResult(false, null, null, null, null, msg);
        }
    }
}
