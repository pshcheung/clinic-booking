import {DatePipe} from '@angular/common';
import {Component, inject, OnInit, signal} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {LanguageService} from '../../../services/language.service';
import {ClientPortalService} from '../../../services/client-portal.service';
import {ApplicationDataStore} from '../../../stores/application-data.store';
import {AdminAppointment, PagedResult, TherapistOption} from '../../../models/client-portal';
import {ClientProfile} from '../../../models/client-portal';

@Component({
  standalone: true,
  selector: 'app-client-dashboard',
  imports: [DatePipe, FormsModule, TranslatePipe],
  templateUrl: './client-dashboard.html',
  styleUrl: './client-dashboard.scss',
})
export class ClientDashboard implements OnInit {
  private readonly portal = inject(ClientPortalService);
  private readonly applicationDataStore = inject(ApplicationDataStore);
  private readonly translations = inject(TranslateService);
  protected readonly title = signal('client.dashboard.title');
  readonly section = signal<'book' | 'appointments' | 'profile'>('book');
  readonly profile = signal<ClientProfile>(this.emptyProfile());
  readonly appointments = signal<PagedResult<AdminAppointment> | null>(null);
  readonly period = signal<'FUTURE' | 'PAST'>('FUTURE');
  readonly pageSize = signal(10);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly lookingForTherapists = signal(false);
  readonly error = signal('');
  readonly success = signal('');
  readonly selectedServices = signal<string[]>([]);
  readonly startDateTime = signal('');
  readonly comments = signal('');
  readonly therapistOptions = signal<TherapistOption[]>([]);
  readonly chosenTherapist = signal('');
  readonly bookingLoading = signal(false);
  readonly therapistLookupComplete = signal(false);
  readonly editingAppointmentId = signal<string | null>(null);
  readonly editServiceCodes = signal<string[]>([]);
  readonly editStartDateTime = signal('');
  readonly editComments = signal('');
  readonly appointmentActionId = signal<string | null>(null);

  constructor() {
    inject(LanguageService).setPageTitle('client.dashboard.documentTitle');
  }

  ngOnInit(): void {
    this.loadProfile();
    this.loadAppointments(0);
  }

  get services() {
    return this.applicationDataStore.applicationData()?.availableServices ?? [];
  }

  get durationMinutes(): number {
    const selected = new Set(this.selectedServices());
    return this.services.filter(service => selected.has(service.code))
      .reduce((total, service) => total + (service.minimumDuration || 0), 0);
  }

  get endDateTime(): string {
    const start = this.startDateTime();
    if (!start || !this.durationMinutes) return '';
    const end = new Date(start);
    end.setMinutes(end.getMinutes() + this.durationMinutes);
    const pad = (value: number) => String(value).padStart(2, '0');
    return `${end.getFullYear()}-${pad(end.getMonth() + 1)}-${pad(end.getDate())}T${pad(end.getHours())}:${pad(end.getMinutes())}:00`;
  }

  serviceName(code: string): string {
    const key = `serviceTypes.${code}`;
    const translated = this.translations.instant(key);
    return typeof translated === 'string' && translated !== key
      ? translated
      : this.services.find(service => service.code === code)?.name ?? code;
  }

  setSection(section: 'book' | 'appointments' | 'profile'): void {
    this.section.set(section);
    this.error.set('');
    this.success.set('');
    if (section === 'appointments' && !this.appointments()) this.loadAppointments(0);
  }

  toggleService(event: Event, code: string): void {
    const checked = (event.target as HTMLInputElement).checked;
    this.selectedServices.update(current => checked
      ? [...new Set([...current, code])]
      : current.filter(item => item !== code));
    this.therapistOptions.set([]);
    this.chosenTherapist.set('');
    this.therapistLookupComplete.set(false);
  }

  setStart(value: string): void {
    this.startDateTime.set(value);
    this.therapistOptions.set([]);
    this.chosenTherapist.set('');
    this.therapistLookupComplete.set(false);
  }

  canFindTherapists(): boolean {
    return this.selectedServices().length > 0 && !!this.startDateTime() && !!this.endDateTime;
  }

  findTherapists(): void {
    if (!this.canFindTherapists()) return;
    this.lookingForTherapists.set(true);
    this.therapistLookupComplete.set(false);
    this.error.set('');
    this.portal.getEligibleTherapists(this.selectedServices(), this.apiDateTime(this.startDateTime()), this.endDateTime)
      .subscribe({
        next: options => { this.therapistOptions.set(options); this.therapistLookupComplete.set(true); this.lookingForTherapists.set(false); },
        error: () => { this.error.set('client.errors.therapists'); this.lookingForTherapists.set(false); },
      });
  }

  submitAppointment(): void {
    if (!this.canFindTherapists() || this.bookingLoading()) return;
    this.bookingLoading.set(true);
    this.error.set('');
    this.success.set('');
    this.portal.requestAppointment({
      requestedServiceCodes: this.selectedServices(),
      startDateTime: this.apiDateTime(this.startDateTime()),
      endDateTime: this.endDateTime,
      comments: this.comments().trim(),
      ...(this.chosenTherapist() ? {therapistId: this.chosenTherapist()} : {}),
    }).subscribe({
      next: () => {
        this.bookingLoading.set(false);
        this.success.set('client.messages.appointmentRequested');
        this.selectedServices.set([]);
        this.startDateTime.set('');
        this.comments.set('');
        this.chosenTherapist.set('');
        this.therapistOptions.set([]);
        this.therapistLookupComplete.set(false);
        this.loadAppointments(0);
      },
      error: () => { this.bookingLoading.set(false); this.error.set('client.errors.requestAppointment'); },
    });
  }

  loadAppointments(page = 0): void {
    this.loading.set(true);
    this.error.set('');
    this.portal.getAppointments(this.period(), page, this.pageSize()).subscribe({
      next: result => { this.appointments.set(result); this.loading.set(false); },
      error: () => { this.error.set('client.errors.appointments'); this.loading.set(false); },
    });
  }

  setPeriod(period: 'FUTURE' | 'PAST'): void {
    this.period.set(period);
    this.loadAppointments(0);
  }

  setPageSize(value: string): void {
    const size = Number(value);
    if (!Number.isFinite(size) || size < 1) return;
    this.pageSize.set(Math.min(size, 50));
    this.loadAppointments(0);
  }

  beginAppointmentEdit(appointment: AdminAppointment): void {
    if (appointment.status !== 'REQUESTED') return;
    this.editingAppointmentId.set(appointment.id);
    this.editServiceCodes.set([...appointment.requestedServiceCodes]);
    this.editStartDateTime.set(this.toDateTimeInput(appointment.startDateTime));
    this.editComments.set(appointment.comments ?? '');
    this.error.set('');
  }

  toggleEditService(event: Event, code: string): void {
    const checked = (event.target as HTMLInputElement).checked;
    this.editServiceCodes.update(current => checked
      ? [...new Set([...current, code])]
      : current.filter(item => item !== code));
  }

  editEndDateTime(): string {
    const start = this.editStartDateTime();
    const codes = new Set(this.editServiceCodes());
    const minutes = this.services.filter(service => codes.has(service.code))
      .reduce((total, service) => total + (service.minimumDuration || 0), 0);
    if (!start || !minutes) return '';
    const end = new Date(start);
    end.setMinutes(end.getMinutes() + minutes);
    const pad = (value: number) => String(value).padStart(2, '0');
    return `${end.getFullYear()}-${pad(end.getMonth() + 1)}-${pad(end.getDate())}T${pad(end.getHours())}:${pad(end.getMinutes())}:00`;
  }

  saveAppointmentEdit(appointment: AdminAppointment): void {
    const endDateTime = this.editEndDateTime();
    if (!this.editStartDateTime() || !endDateTime || !this.editServiceCodes().length) return;
    this.appointmentActionId.set(appointment.id);
    this.error.set('');
    this.portal.updateAppointment(appointment.id, {
      requestedServiceCodes: this.editServiceCodes(),
      startDateTime: this.apiDateTime(this.editStartDateTime()),
      endDateTime,
      comments: this.editComments().trim(),
    }).subscribe({
      next: () => {
        this.editingAppointmentId.set(null);
        this.appointmentActionId.set(null);
        this.loadAppointments(this.appointments()?.number ?? 0);
      },
      error: () => {
        this.appointmentActionId.set(null);
        this.error.set('client.errors.updateAppointment');
      },
    });
  }

  cancelAppointment(appointment: AdminAppointment): void {
    if (appointment.status !== 'REQUESTED' && appointment.status !== 'ACCEPTED') return;
    this.appointmentActionId.set(appointment.id);
    this.error.set('');
    this.portal.cancelAppointment(appointment.id).subscribe({
      next: () => {
        this.appointmentActionId.set(null);
        this.loadAppointments(this.appointments()?.number ?? 0);
      },
      error: () => {
        this.appointmentActionId.set(null);
        this.error.set('client.errors.cancelAppointment');
      },
    });
  }

  cancelEdit(): void {
    this.editingAppointmentId.set(null);
  }

  loadProfile(): void {
    this.loading.set(true);
    this.portal.getProfile().subscribe({
      next: profile => { this.profile.set({...this.emptyProfile(), ...profile}); this.loading.set(false); },
      error: () => { this.error.set('client.errors.profile'); this.loading.set(false); },
    });
  }

  saveProfile(): void {
    this.saving.set(true);
    this.error.set('');
    this.success.set('');
    this.portal.updateProfile(this.profile()).subscribe({
      next: profile => { this.profile.set({...this.emptyProfile(), ...profile}); this.saving.set(false); this.success.set('client.messages.profileSaved'); },
      error: () => { this.saving.set(false); this.error.set('client.errors.saveProfile'); },
    });
  }

  setProfileField(field: keyof ClientProfile, value: string): void {
    this.profile.update(profile => ({...profile, [field]: value}));
  }

  setProfilePhone(value: string): void {
    const digits = value.replace(/\D/g, '').slice(0, 10);
    let formatted = digits;
    if (digits.length > 3) formatted = `(${digits.slice(0, 3)}) ${digits.slice(3, 6)}`;
    else if (digits.length) formatted = `(${digits}`;
    if (digits.length > 6) formatted += `-${digits.slice(6)}`;
    this.setProfileField('phoneNumber', formatted);
  }

  formatServices(codes: string[]): string {
    return (codes ?? []).map(code => this.serviceName(code)).join(', ') || '—';
  }

  private apiDateTime(value: string): string {
    return value.length === 16 ? `${value}:00` : value;
  }

  private toDateTimeInput(value: string): string {
    const date = new Date(value);
    const local = new Date(date.getTime() - date.getTimezoneOffset() * 60_000);
    return local.toISOString().slice(0, 16);
  }

  private emptyProfile(): ClientProfile {
    return {firstName: '', lastName: '', birthDate: null, gender: '', phoneNumber: '', addressLine1: '',
      addressLine2: '', city: '', province: '', emailAddress: ''};
  }
}
