package com.zhiron.maas.ai.wallet.controller;

import com.zhiron.maas.ai.common.Result;
import com.zhiron.maas.ai.wallet.entity.SysTransaction;
import com.zhiron.maas.ai.wallet.entity.SysWallet;
import com.zhiron.maas.ai.wallet.service.WalletService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/wallet")
@RequiredArgsConstructor
@Api(tags = "钱包管理接口")
public class WalletController {

    private final WalletService walletService;

    @GetMapping("/balance")
    @ApiOperation(value = "查询余额")
    public Result<SysWallet> getBalance() {
        SysWallet wallet = walletService.getWallet();
        return Result.success(wallet);
    }

    @PostMapping("/recharge")
    @ApiOperation(value = "充值")
    public Result<SysWallet> recharge(@RequestBody Map<String, Object> params) {
        Object amountObj = params.get("amount");
        BigDecimal amount;
        if (amountObj instanceof Number) {
            amount = new BigDecimal(amountObj.toString());
        } else {
            amount = new BigDecimal(amountObj.toString());
        }
        SysWallet wallet = walletService.recharge(amount);
        return Result.success(wallet);
    }

    @GetMapping("/transactions")
    @ApiOperation(value = "交易记录")
    public Result<List<SysTransaction>> getTransactions() {
        List<SysTransaction> transactions = walletService.getTransactions();
        return Result.success(transactions);
    }
}
