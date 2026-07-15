<template>
  <div class="wallet-container">
    <!-- 余额卡片 -->
    <div class="balance-card">
      <div class="balance-info">
        <div class="balance-label">账户余额</div>
        <div class="balance-amount">
          <span class="currency">¥</span>
          <span class="amount">{{ wallet.balance || '0.00' }}</span>
        </div>
        <div class="balance-stats">
          <div class="stat">
            <span class="stat-label">累计充值</span>
            <span class="stat-value">¥{{ wallet.totalRecharged || '0.00' }}</span>
          </div>
          <div class="stat">
            <span class="stat-label">累计消费</span>
            <span class="stat-value">¥{{ wallet.totalConsumed || '0.00' }}</span>
          </div>
        </div>
      </div>
      <div class="balance-actions">
        <el-button type="primary" icon="el-icon-plus" @click="showRechargeDialog">充值</el-button>
      </div>
    </div>

    <!-- 快捷充值 -->
    <div class="quick-recharge">
      <h3>快捷充值</h3>
      <div class="amount-options">
        <div
          v-for="item in amountOptions"
          :key="item"
          class="amount-option"
          :class="{ selected: selectedAmount === item }"
          @click="selectedAmount = item"
        >
          <span class="amount">¥{{ item }}</span>
          <span v-if="item >= 100" class="bonus">送{{ Math.floor(item * 0.1) }}</span>
        </div>
      </div>
      <el-button type="primary" size="large" class="recharge-btn" @click="handleRecharge">
        立即充值 ¥{{ selectedAmount }}
      </el-button>
    </div>

    <!-- 交易记录 -->
    <div class="transaction-card">
      <h3>交易记录</h3>
      <el-table :data="transactions" v-loading="loading" style="width: 100%">
        <el-table-column prop="createdAt" label="时间" width="180" />
        <el-table-column prop="type" label="类型" width="100">
          <template slot-scope="{ row }">
            <el-tag :type="row.type === 'recharge' ? 'success' : 'danger'" size="small">
              {{ row.type === 'recharge' ? '充值' : '消费' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="amount" label="金额" width="120">
          <template slot-scope="{ row }">
            <span :class="row.type === 'recharge' ? 'income' : 'expense'">
              {{ row.type === 'recharge' ? '+' : '' }}{{ row.amount }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="balanceAfter" label="余额" width="120">
          <template slot-scope="{ row }">
            ¥{{ row.balanceAfter }}
          </template>
        </el-table-column>
        <el-table-column prop="description" label="说明" />
      </el-table>

      <div v-if="transactions.length === 0 && !loading" class="empty-state">
        <i class="el-icon-document"></i>
        <p>暂无交易记录</p>
      </div>
    </div>

    <!-- 充值对话框 -->
    <el-dialog title="充值" :visible.sync="dialogVisible" width="400px">
      <el-form :model="rechargeForm" label-width="80px">
        <el-form-item label="充值金额">
          <el-input-number v-model="rechargeForm.amount" :min="1" :max="10000" :step="10" />
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="recharging" @click="confirmRecharge">确认充值</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { getBalance, recharge, getTransactions } from '@/api/wallet'

export default {
  name: 'Wallet',
  data() {
    return {
      wallet: {},
      transactions: [],
      loading: false,
      dialogVisible: false,
      recharging: false,
      selectedAmount: 50,
      amountOptions: [10, 50, 100, 200, 500, 1000],
      rechargeForm: {
        amount: 50
      }
    }
  },
  created() {
    this.fetchWallet()
    this.fetchTransactions()
  },
  methods: {
    async fetchWallet() {
      try {
        const res = await getBalance()
        this.wallet = res.data
      } catch (e) {
        this.$message.error('获取余额失败')
      }
    },
    async fetchTransactions() {
      this.loading = true
      try {
        const res = await getTransactions()
        this.transactions = res.data || []
      } catch (e) {
        this.$message.error('获取交易记录失败')
      } finally {
        this.loading = false
      }
    },
    showRechargeDialog() {
      this.rechargeForm.amount = this.selectedAmount
      this.dialogVisible = true
    },
    async handleRecharge() {
      this.rechargeForm.amount = this.selectedAmount
      await this.confirmRecharge()
    },
    async confirmRecharge() {
      this.recharging = true
      try {
        await recharge({ amount: this.rechargeForm.amount })
        this.$message.success('充值成功')
        this.dialogVisible = false
        this.fetchWallet()
        this.fetchTransactions()
      } catch (e) {
        this.$message.error(e.message || '充值失败')
      } finally {
        this.recharging = false
      }
    }
  }
}
</script>

<style scoped>
.wallet-container {
  padding: 24px;
}

.balance-card {
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  border-radius: 16px;
  padding: 32px;
  color: #fff;
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.balance-label {
  font-size: 14px;
  opacity: 0.8;
  margin-bottom: 8px;
}

.balance-amount {
  margin-bottom: 24px;
}

.balance-amount .currency {
  font-size: 24px;
  margin-right: 4px;
}

.balance-amount .amount {
  font-size: 48px;
  font-weight: 700;
}

.balance-stats {
  display: flex;
  gap: 32px;
}

.stat {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.stat-label {
  font-size: 12px;
  opacity: 0.7;
}

.stat-value {
  font-size: 16px;
  font-weight: 600;
}

.balance-actions .el-button {
  background: rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.3);
  color: #fff;
}

.balance-actions .el-button:hover {
  background: rgba(255, 255, 255, 0.3);
}

.quick-recharge {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  margin-bottom: 24px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

.quick-recharge h3 {
  margin: 0 0 16px;
  font-size: 16px;
  color: #1e293b;
}

.amount-options {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-bottom: 20px;
}

.amount-option {
  border: 2px solid #e2e8f0;
  border-radius: 12px;
  padding: 16px;
  text-align: center;
  cursor: pointer;
  transition: all 0.2s ease;
}

.amount-option:hover {
  border-color: #a5b4fc;
}

.amount-option.selected {
  border-color: #6366f1;
  background: rgba(99, 102, 241, 0.04);
}

.amount-option .amount {
  display: block;
  font-size: 20px;
  font-weight: 600;
  color: #1e293b;
}

.amount-option .bonus {
  display: inline-block;
  margin-top: 4px;
  padding: 2px 8px;
  background: #fef3c7;
  color: #d97706;
  border-radius: 4px;
  font-size: 12px;
}

.recharge-btn {
  width: 100%;
  height: 48px;
  font-size: 16px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  border: none;
  border-radius: 12px;
}

.transaction-card {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

.transaction-card h3 {
  margin: 0 0 16px;
  font-size: 16px;
  color: #1e293b;
}

.income {
  color: #10b981;
  font-weight: 600;
}

.expense {
  color: #ef4444;
  font-weight: 600;
}

.empty-state {
  text-align: center;
  padding: 40px 0;
  color: #94a3b8;
}

.empty-state i {
  font-size: 40px;
  margin-bottom: 12px;
}

.empty-state p {
  margin: 0;
}
</style>
