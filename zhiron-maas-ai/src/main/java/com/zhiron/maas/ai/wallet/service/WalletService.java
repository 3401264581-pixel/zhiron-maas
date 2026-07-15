package com.zhiron.maas.ai.wallet.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhiron.maas.ai.auth.utils.UserContext;
import com.zhiron.maas.ai.common.ResultCode;
import com.zhiron.maas.ai.exception.BizException;
import com.zhiron.maas.ai.wallet.entity.SysTransaction;
import com.zhiron.maas.ai.wallet.entity.SysWallet;
import com.zhiron.maas.ai.wallet.mapper.SysTransactionMapper;
import com.zhiron.maas.ai.wallet.mapper.SysWalletMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WalletService {

    private final SysWalletMapper walletMapper;
    private final SysTransactionMapper transactionMapper;

    public SysWallet getWallet() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }

        SysWallet wallet = walletMapper.selectById(userId);
        if (wallet == null) {
            wallet = new SysWallet();
            wallet.setUserId(userId);
            wallet.setBalance(BigDecimal.ZERO);
            wallet.setTotalRecharged(BigDecimal.ZERO);
            wallet.setTotalConsumed(BigDecimal.ZERO);
            walletMapper.insert(wallet);
        }
        return wallet;
    }

    @Transactional
    public SysWallet recharge(BigDecimal amount) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "充值金额必须大于0");
        }

        SysWallet wallet = walletMapper.selectById(userId);
        if (wallet == null) {
            wallet = new SysWallet();
            wallet.setUserId(userId);
            wallet.setBalance(BigDecimal.ZERO);
            wallet.setTotalRecharged(BigDecimal.ZERO);
            wallet.setTotalConsumed(BigDecimal.ZERO);
            walletMapper.insert(wallet);
        }

        wallet.setBalance(wallet.getBalance().add(amount));
        wallet.setTotalRecharged(wallet.getTotalRecharged().add(amount));
        wallet.setUpdatedAt(LocalDateTime.now());
        walletMapper.updateById(wallet);

        SysTransaction transaction = new SysTransaction();
        transaction.setUserId(userId);
        transaction.setType("recharge");
        transaction.setAmount(amount);
        transaction.setBalanceAfter(wallet.getBalance());
        transaction.setDescription("账户充值");
        transactionMapper.insert(transaction);

        return wallet;
    }

    @Transactional
    public void consume(Long userId, BigDecimal amount, String description) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }

        SysWallet wallet = walletMapper.selectById(userId);
        if (wallet == null || wallet.getBalance().compareTo(amount) < 0) {
            throw new BizException(ResultCode.TOKEN_EXCEEDED.getCode(), "余额不足，请充值");
        }

        wallet.setBalance(wallet.getBalance().subtract(amount));
        wallet.setTotalConsumed(wallet.getTotalConsumed().add(amount));
        wallet.setUpdatedAt(LocalDateTime.now());
        walletMapper.updateById(wallet);

        SysTransaction transaction = new SysTransaction();
        transaction.setUserId(userId);
        transaction.setType("consume");
        transaction.setAmount(amount.negate());
        transaction.setBalanceAfter(wallet.getBalance());
        transaction.setDescription(description);
        transactionMapper.insert(transaction);
    }

    /**
     * 为指定用户创建初始钱包
     */
    public void createWallet(Long userId) {
        SysWallet wallet = walletMapper.selectById(userId);
        if (wallet == null) {
            wallet = new SysWallet();
            wallet.setUserId(userId);
            wallet.setBalance(BigDecimal.ZERO);
            wallet.setTotalRecharged(BigDecimal.ZERO);
            wallet.setTotalConsumed(BigDecimal.ZERO);
            walletMapper.insert(wallet);
        }
    }

    public List<SysTransaction> getTransactions() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }

        return transactionMapper.selectList(
                new LambdaQueryWrapper<SysTransaction>()
                        .eq(SysTransaction::getUserId, userId)
                        .orderByDesc(SysTransaction::getCreatedAt));
    }
}
