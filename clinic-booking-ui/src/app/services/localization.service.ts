import {DOCUMENT, registerLocaleData} from '@angular/common';
import localeFrCa from '@angular/common/locales/fr-CA';
import {inject, Injectable, signal} from '@angular/core';
import {TranslateService} from '@ngx-translate/core';

export type AppLanguage = 'en' | 'fr';
const STORAGE_KEY = 'clinic-booking-language';

@Injectable({providedIn: 'root'})
export class LocalizationService {
  private readonly translate = inject(TranslateService);
  private readonly document = inject(DOCUMENT);
  readonly currentLanguage = signal<AppLanguage>('en');

  constructor() {
    registerLocaleData(localeFrCa, 'fr-CA');
    const saved = this.readSavedLanguage();
    this.setLanguage(saved);
  }

  setLanguage(language: AppLanguage): void {
    this.currentLanguage.set(language);
    this.translate.use(language).subscribe();
    this.document.documentElement.lang = language;
    try {
      localStorage.setItem(STORAGE_KEY, language);
    } catch {
      // Language selection still works when browser storage is unavailable.
    }
  }

  private readSavedLanguage(): AppLanguage {
    try {
      return localStorage.getItem(STORAGE_KEY) === 'fr' ? 'fr' : 'en';
    } catch {
      return 'en';
    }
  }
}
