import {signal} from '@angular/core';
import {TestBed} from '@angular/core/testing';
import {provideRouter} from '@angular/router';
import {provideTranslateService} from '@ngx-translate/core';
import Keycloak from 'keycloak-js';
import {KEYCLOAK_EVENT_SIGNAL, KeycloakEventType} from 'keycloak-angular';
import {LocalizationService} from '../../services/localization.service';
import {Header} from './header';

describe('Header', () => {
  it('updates sign-in controls on logout and delegates language selection', async () => {
    const events = signal({type: KeycloakEventType.Ready, args: true});
    const language = {currentLanguage: signal<'en' | 'fr'>('en'), setLanguage: vi.fn()};
    await TestBed.configureTestingModule({
      imports: [Header],
      providers: [provideRouter([]), provideTranslateService(),
        {provide: Keycloak, useValue: {hasResourceRole: () => false, hasRealmRole: () => false, logout: vi.fn()}},
        {provide: KEYCLOAK_EVENT_SIGNAL, useValue: events},
        {provide: LocalizationService, useValue: language}],
    }).compileComponents();
    const fixture = TestBed.createComponent(Header);
    fixture.detectChanges();
    expect(fixture.componentInstance.authenticated).toBe(true);
    events.set({type: KeycloakEventType.AuthLogout, args: true});
    fixture.detectChanges();
    expect(fixture.componentInstance.authenticated).toBe(false);
    (fixture.nativeElement as HTMLElement).querySelectorAll<HTMLButtonElement>('.language-switch button')[1].click();
    expect(language.setLanguage).toHaveBeenCalledWith('fr');
  });
});
