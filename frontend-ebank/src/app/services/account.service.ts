import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { BankAccount } from '../models/bank-account.model';

@Injectable({ providedIn: 'root' })
export class AccountService {
  private base = environment.gatewayUrl;
  constructor(private http: HttpClient) {}

  getAccounts(): Observable<BankAccount[]> {
    return this.http.get<BankAccount[]>(`${this.base}/accounts`);
  }
  getAccount(id: string): Observable<BankAccount> {
    return this.http.get<BankAccount>(`${this.base}/accounts/${id}`);
  }
  getAccountsByCustomer(customerId: number): Observable<BankAccount[]> {
    return this.http.get<BankAccount[]>(`${this.base}/accounts/customer/${customerId}`);
  }
}
