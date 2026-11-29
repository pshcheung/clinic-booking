import {DatePipe, KeyValuePipe} from '@angular/common';
import {Component, inject, OnInit, signal} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {TranslatePipe} from '@ngx-translate/core';
import {AdminDashboard} from '../../admin/admin-dashboard/admin-dashboard';
import {LanguageService} from '../../../services/language.service';
import {ManagerService} from '../../../services/manager.service';
import {ApplicationAccessAction, ManagerBusinessReport, ManagerClient, ManagerEmployee} from '../../../models/manager';
import {ManagerEmployeeUpdate} from '../../../models/manager';
import {ApplicationDataStore} from '../../../stores/application-data.store';

@Component({
  standalone: true,
  selector: 'app-manager-dashboard',
  imports: [AdminDashboard, DatePipe, FormsModule, KeyValuePipe, TranslatePipe],
  templateUrl: './manager-dashboard.html',
  styleUrl: './manager-dashboard.scss',
})
export class ManagerDashboard implements OnInit {
  private readonly manager = inject(ManagerService);
  private readonly applicationDataStore = inject(ApplicationDataStore);
  protected readonly title = signal('manager.dashboard.title');
  readonly section = signal<'operations' | 'reports' | 'employees' | 'clients'>('operations');
  readonly employees = signal<ManagerEmployee[]>([]);
  readonly employeeFirstNameInput = signal('');
  readonly employeeLastNameInput = signal('');
  readonly employeeFirstNameFilter = signal('');
  readonly employeeLastNameFilter = signal('');
  readonly employeePage = signal(0);
  readonly employeeTotalPages = signal(0);
  readonly employeeTotalElements = signal(0);
  readonly clients = signal<ManagerClient[]>([]);
  readonly clientFirstNameInput = signal('');
  readonly clientLastNameInput = signal('');
  readonly clientPhoneInput = signal('');
  readonly clientEmailInput = signal('');
  readonly clientFirstNameFilter = signal('');
  readonly clientLastNameFilter = signal('');
  readonly clientPhoneFilter = signal('');
  readonly clientEmailFilter = signal('');
  readonly clientPage = signal(0);
  readonly clientTotalPages = signal(0);
  readonly clientTotalElements = signal(0);
  readonly report = signal<ManagerBusinessReport | null>(null);
  readonly loading = signal(false);
  readonly busyId = signal('');
  readonly editingEmployee = signal<ManagerEmployee | null>(null);
  readonly employeeEdit = signal<ManagerEmployeeUpdate | null>(null);
  readonly pendingAccessAction = signal<ApplicationAccessAction | null>(null);
  readonly accessComment = signal('');
  readonly error = signal('');
  readonly success = signal('');
  readonly startDate = signal(this.firstOfMonth());
  readonly endDate = signal(this.today());

  constructor() { inject(LanguageService).setPageTitle('manager.dashboard.documentTitle'); }
  ngOnInit(): void { }

  get services() { return this.applicationDataStore.applicationData()?.availableServices ?? []; }

  selectSection(section: 'operations' | 'reports' | 'employees' | 'clients'): void {
    this.section.set(section); this.error.set(''); this.success.set('');
    if (section === 'employees' && !this.employees().length) this.loadEmployees();
    if (section === 'clients' && !this.clients().length) this.loadClients();
  }

  searchEmployees(): void {
    this.employeeFirstNameFilter.set(this.employeeFirstNameInput().trim());
    this.employeeLastNameFilter.set(this.employeeLastNameInput().trim());
    this.loadEmployees(0);
  }

  searchClients(): void {
    this.clientFirstNameFilter.set(this.clientFirstNameInput().trim());
    this.clientLastNameFilter.set(this.clientLastNameInput().trim());
    this.clientPhoneFilter.set(this.clientPhoneInput().trim());
    this.clientEmailFilter.set(this.clientEmailInput().trim());
    this.loadClients(0);
  }

  loadEmployees(page = this.employeePage()): void {
    this.loading.set(true); this.error.set('');
    this.manager.getEmployees(this.employeeFirstNameFilter(), this.employeeLastNameFilter(), page, 25).subscribe({next: result => {
      this.employees.set(result.content); this.employeePage.set(result.number);
      this.employeeTotalPages.set(result.totalPages); this.employeeTotalElements.set(result.totalElements);
      this.loading.set(false);
    },
      error: () => { this.error.set('manager.errors.people'); this.loading.set(false); }});
  }

  loadClients(page = this.clientPage()): void {
    this.loading.set(true); this.error.set('');
    this.manager.getClients(this.clientFirstNameFilter(), this.clientLastNameFilter(), this.clientPhoneFilter(), this.clientEmailFilter(), page, 25).subscribe({next: result => {
      this.clients.set(result.content); this.clientPage.set(result.number);
      this.clientTotalPages.set(result.totalPages); this.clientTotalElements.set(result.totalElements);
      this.loading.set(false);
    },
      error: () => { this.error.set('manager.errors.people'); this.loading.set(false); }});
  }

  openAccessDialog(person: ManagerEmployee | ManagerClient, kind: 'employee' | 'client', enabled: boolean): void {
    this.pendingAccessAction.set({person, kind, enabled});
    this.accessComment.set('');
  }

  closeAccessDialog(): void { this.pendingAccessAction.set(null); this.accessComment.set(''); }

  confirmAccessChange(): void {
    const action = this.pendingAccessAction(), comment = this.accessComment().trim();
    if (!action || !comment) return;
    const id = action.person.id;
    this.busyId.set(id); this.error.set(''); this.success.set('');
    const request = action.kind === 'employee'
      ? this.manager.setEmployeeAccess(id, action.enabled, comment)
      : this.manager.setClientAccess(id, action.enabled, comment);
    request.subscribe({
      next: updated => {
        if (action.kind === 'employee') this.employees.update(rows => rows.map(row => row.id === id ? updated as ManagerEmployee : row));
        else this.clients.update(rows => rows.map(row => row.id === id ? updated as ManagerClient : row));
        this.busyId.set(''); this.closeAccessDialog();
        this.success.set(action.enabled ? 'manager.messages.accessEnabled' : 'manager.messages.accessDisabled');
      },
      error: () => { this.busyId.set(''); this.error.set('manager.errors.access'); },
    });
  }

  openEmployeeEditor(employee: ManagerEmployee): void {
    this.editingEmployee.set(employee);
    this.employeeEdit.set({
      firstName: employee.firstName ?? '', lastName: employee.lastName ?? '', emailAddress: employee.emailAddress ?? '',
      contactPhoneNumber: employee.contactPhoneNumber ?? '', gender: employee.gender ?? '', birthDate: employee.birthDate ?? null,
      addressLine1: employee.addressLine1 ?? '', addressLine2: employee.addressLine2 ?? '', city: employee.city ?? '',
      province: employee.province ?? '', yearsOfExperience: employee.yearsOfExperience ?? 0,
      description: employee.description ?? '', specializations: [...(employee.specializations ?? [])],
    });
  }

  closeEmployeeEditor(): void { this.editingEmployee.set(null); this.employeeEdit.set(null); }

  setEmployeeEdit(field: keyof ManagerEmployeeUpdate, value: string | number | null): void {
    this.employeeEdit.update(edit => edit ? {...edit, [field]: value} : edit);
  }

  toggleEmployeeSpecialization(event: Event, code: string): void {
    const checked = (event.target as HTMLInputElement).checked;
    this.employeeEdit.update(edit => edit ? {...edit, specializations: checked
      ? [...new Set([...edit.specializations, code])]
      : edit.specializations.filter(item => item !== code)} : edit);
  }

  saveEmployee(): void {
    const employee = this.editingEmployee(), changes = this.employeeEdit();
    if (!employee || !changes) return;
    this.busyId.set(employee.id); this.error.set(''); this.success.set('');
    this.manager.updateEmployee(employee.id, changes).subscribe({
      next: updated => {
        this.employees.update(rows => rows.map(row => row.id === updated.id ? updated : row));
        this.busyId.set(''); this.closeEmployeeEditor(); this.success.set('manager.messages.employeeUpdated');
      },
      error: () => { this.busyId.set(''); this.error.set('manager.errors.updateEmployee'); },
    });
  }

  generateReport(): void {
    if (!this.startDate() || !this.endDate() || this.startDate() > this.endDate()) return;
    this.loading.set(true); this.error.set('');
    this.manager.getBusinessReport(this.startDate(), this.endDate()).subscribe({
      next: value => { this.report.set(value); this.loading.set(false); },
      error: () => { this.error.set('manager.errors.report'); this.loading.set(false); },
    });
  }

  exportReport(): void {
    const report = this.report(); if (!report) return;
    const rows: (string | number)[][] = [
      ['Business report', `${report.startDate} to ${report.endDate}`],
      ['Appointments', String(report.appointmentCount)], ['Unique clients', String(report.uniqueClients)],
      ['Completed', String(report.completedCount)], ['Cancelled', String(report.cancelledCount)], ['Requested', String(report.requestedCount)],
      [], ['Appointments by status'], ...Object.entries(report.appointmentsByStatus),
      [], ['Appointments by service'], ...Object.entries(report.appointmentsByService),
      [], ['Appointments by therapist'], ...Object.entries(report.appointmentsByTherapist),
    ];
    const csv = rows.map(row => row.map(value => `"${String(value ?? '').replaceAll('"', '""')}"`).join(',')).join('\r\n');
    const url = URL.createObjectURL(new Blob([csv], {type: 'text/csv;charset=utf-8'}));
    const link = document.createElement('a'); link.href = url; link.download = `clinic-report-${report.startDate}-${report.endDate}.csv`;
    link.click(); URL.revokeObjectURL(url);
  }

  fullName(person: ManagerEmployee | ManagerClient): string { return [person.firstName, person.lastName].filter(Boolean).join(' ') || '—'; }
  address(person: ManagerEmployee | ManagerClient): string { return [person.addressLine1, person.addressLine2, person.city, person.province].filter(Boolean).join(', ') || '—'; }
  employeeEnabled(person: ManagerEmployee): boolean {
    return person.applicationAccessEnabled ?? person.status?.toUpperCase() !== 'DISABLED';
  }
  clientEnabled(person: ManagerClient): boolean { return person.applicationAccessEnabled !== false; }

  private firstOfMonth(): string { const now = new Date(); return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-01`; }
  private today(): string { const now = new Date(); return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`; }
}
