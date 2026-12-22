import { Component, OnInit } from '@angular/core';
import { BankAccount } from '../../models/bank-account.model';
import { AccountService } from '../../services/account.service';

@Component({
  selector: 'app-accounts',
  standalone: false,
  templateUrl: './accounts.component.html'
})
export class AccountsComponent implements OnInit {
  accounts: BankAccount[] = [];
  loading = false;
  error = '';

  constructor(private accountService: AccountService) {}

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading = true;
    this.error = '';
    this.accountService.getAccounts().subscribe({
      next: data => { this.accounts = data; this.loading = false; },
      error: () => { this.error = 'Impossible de charger les comptes (gateway/ebank-service).'; this.loading = false; }
    });
  }

  badgeClass(type: string): string {
    return type === 'SAVING_ACCOUNT' ? 'bg-success' : 'bg-primary';
  }
}
