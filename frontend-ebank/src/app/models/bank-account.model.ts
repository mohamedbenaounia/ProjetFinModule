import { Customer } from './customer.model';

export interface BankAccount {
  accountId: string;
  balance: number;
  createdAt: string;
  currency: string;
  type: 'CURRENT_ACCOUNT' | 'SAVING_ACCOUNT';
  customerId: number;
  customer?: Customer;
}
