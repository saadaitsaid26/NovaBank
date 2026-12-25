import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { keycloak } from '../../core/auth';

type Loan = {
  reference: string;
  amount: number;
  durationMonths: number;
  status: string;
  decisionReason?: string;
  submittedAt: string;
  channel: string;
};
type Notice = { reference: string; status: string; reason?: string; createdAt: string };
type Customer = { id: number; name: string; email: string };
type BankAccount = {
  id: string;
  type: string;
  balance: number;
  createdAt: string;
  customerId: number;
  customer?: Customer;
};
type Section = 'loans' | 'customers' | 'accounts';
type Decision = 'ACCEPTED' | 'REFUSED';

@Component({
  selector: 'app-portal',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './portal.page.html'
})
export class PortalPage {
  private readonly http = inject(HttpClient);
  private readonly api = '/api';

  readonly botUsername = 'novabank_bot';
  readonly today = new Date();

  signedIn = !!keycloak.authenticated;
  username = String(keycloak.tokenParsed?.['preferred_username'] || '');
  advisor =
    Array.isArray((keycloak.tokenParsed?.['realm_access'] as any)?.roles) &&
    ((keycloak.tokenParsed?.['realm_access'] as any).roles as string[]).includes('ADVISOR');

  amount = 12000;
  duration = 36;
  submitting = signal(false);
  confirmation = signal('');
  error = signal('');
  applications: Loan[] = [];
  notices: Notice[] = [];

  activeSection: Section = 'loans';
  customers: Customer[] = [];
  accounts: BankAccount[] = [];
  customerSearch = '';
  accountSearch = '';
  selectedCustomer = signal<Customer | null>(null);
  selectedAccount = signal<BankAccount | null>(null);
  customerDetailsLoading = signal(false);
  accountDetailsLoading = signal(false);
  directoryError = signal('');

  telegramCode = signal('');
  telegramLinkBusy = signal(false);
  telegramLinkError = signal('');

  from = new Date(Date.now() - 30 * 86400000).toISOString().slice(0, 10);
  to = this.today.toISOString().slice(0, 10);
  dashboard = { pending: 0, accepted: 0, refused: 0, averageDecisionHours: 0 };

  constructor() {
    if (!this.signedIn) {
      return;
    }
    if (this.advisor) {
      this.loadAdvisor();
    } else {
      this.loadMine();
      this.loadNotices();
    }
  }

  get filteredCustomers() {
    const query = this.customerSearch.trim().toLowerCase();
    return this.customers.filter(customer =>
      !query ||
      String(customer.id).includes(query) ||
      customer.name.toLowerCase().includes(query) ||
      customer.email.toLowerCase().includes(query));
  }

  get filteredAccounts() {
    const query = this.accountSearch.trim().toLowerCase();
    return this.accounts.filter(account =>
      !query ||
      account.id.toLowerCase().includes(query) ||
      account.type.toLowerCase().includes(query) ||
      String(account.customerId).includes(query));
  }

  setSection(section: Section) {
    this.activeSection = section;
    this.directoryError.set('');
    if (section === 'customers') {
      this.loadCustomers();
    }
    if (section === 'accounts') {
      this.loadAccounts();
    }
  }

  loadCustomers() {
    this.selectedCustomer.set(null);
    this.directoryError.set('');
    this.http.get<Customer[]>(`${this.api}/customers-service/customers`).subscribe({
      next: customers => this.customers = customers,
      error: () => this.directoryError.set('Impossible de charger les clients.')
    });
  }

  loadAccounts() {
    this.selectedAccount.set(null);
    this.directoryError.set('');
    this.http.get<BankAccount[]>(`${this.api}/accounts-service/accounts`).subscribe({
      next: accounts => this.accounts = accounts,
      error: () => this.directoryError.set('Impossible de charger les comptes.')
    });
  }

  showCustomer(customer: Customer) {
    this.customerDetailsLoading.set(true);
    this.selectedCustomer.set(null);
    this.directoryError.set('');
    this.http.get<Customer>(`${this.api}/customers-service/customers/${customer.id}`).subscribe({
      next: details => {
        this.selectedCustomer.set(details);
        this.customerDetailsLoading.set(false);
      },
      error: () => {
        this.directoryError.set('Impossible de charger la fiche client.');
        this.customerDetailsLoading.set(false);
      }
    });
  }

  showAccount(account: BankAccount) {
    this.accountDetailsLoading.set(true);
    this.selectedAccount.set(null);
    this.directoryError.set('');
    this.http.get<BankAccount>(`${this.api}/accounts-service/accounts/${account.id}`).subscribe({
      next: details => {
        this.selectedAccount.set(details);
        this.accountDetailsLoading.set(false);
      },
      error: () => {
        this.directoryError.set('Impossible de charger le détail du compte.');
        this.accountDetailsLoading.set(false);
      }
    });
  }

  closeDetails() {
    this.selectedCustomer.set(null);
    this.selectedAccount.set(null);
    this.customerDetailsLoading.set(false);
    this.accountDetailsLoading.set(false);
  }

  login() {
    keycloak.login();
  }

  logout() {
    keycloak.logout({ redirectUri: location.origin });
  }

  submit() {
    if (this.submitting()) {
      return;
    }
    this.submitting.set(true);
    this.error.set('');
    this.confirmation.set('');
    this.http.post<Loan>(`${this.api}/loans-service/api/loan-applications`, {
      amount: this.amount,
      durationMonths: this.duration
    }).pipe(finalize(() => this.submitting.set(false))).subscribe({
      next: loan => {
        this.confirmation.set(loan.reference);
        this.loadMine();
      },
      error: () => this.error.set('Le dépôt a échoué. Réessayez dans quelques instants.')
    });
  }

  loadMine() {
    this.http.get<Loan[]>(`${this.api}/loans-service/api/loan-applications/mine`).subscribe({
      next: loans => this.applications = loans,
      error: () => this.applications = []
    });
  }

  loadNotices() {
    this.http.get<Notice[]>(`${this.api}/notifications-service/api/notifications`).subscribe({
      next: notices => this.notices = notices,
      error: () => this.notices = []
    });
  }

  createTelegramLink() {
    this.telegramLinkBusy.set(true);
    this.telegramLinkError.set('');
    this.http.post<{ code: string }>(`${this.api}/loans-service/api/loan-applications/telegram-link`, {}).subscribe({
      next: response => {
        this.telegramCode.set(response.code);
        this.telegramLinkBusy.set(false);
      },
      error: () => {
        this.telegramLinkError.set('Impossible de générer le code. Réessayez.');
        this.telegramLinkBusy.set(false);
      }
    });
  }

  loadAdvisor() {
    const query = `from=${this.from}&to=${this.to}`;
    this.http.get<any>(`${this.api}/loans-service/api/loan-applications/dashboard?${query}`).subscribe({
      next: metrics => this.dashboard = metrics
    });
    this.http.get<Loan[]>(`${this.api}/loans-service/api/loan-applications?${query}`).subscribe({
      next: loans => this.applications = loans
    });
  }

  decide(item: Loan, decision: Decision) {
    const reason = window.prompt(`Motif de la décision pour ${item.reference}`);
    if (!reason?.trim()) {
      return;
    }
    this.http.post(`${this.api}/loans-service/api/loan-applications/${item.reference}/decision`, {
      decision,
      reason
    }).subscribe({ next: () => this.loadAdvisor() });
  }

  label(status: string) {
    return ({ PENDING: 'En attente', ACCEPTED: 'Acceptée', REFUSED: 'Refusée' } as Record<string, string>)[status] || status;
  }
}
