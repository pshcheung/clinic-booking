import {Component} from '@angular/core';
import {TestBed} from '@angular/core/testing';
import {provideRouter} from '@angular/router';
import {provideTranslateService} from '@ngx-translate/core';
import {App} from './app';
import {Header} from './components/header/header';
import {Footer} from './components/footer/footer';
import {LocalizationService} from './services/localization.service';

@Component({selector: 'app-header', template: ''})
class HeaderStub {}
@Component({selector: 'app-footer', template: ''})
class FooterStub {}

describe('App layout', () => {
  it('provides a skip link and main region for routed content', async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideTranslateService(), {provide: LocalizationService, useValue: {}}],
    }).overrideComponent(App, {
      remove: {imports: [Header, Footer]}, add: {imports: [HeaderStub, FooterStub]},
    }).compileComponents();
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    const root = fixture.nativeElement as HTMLElement;
    expect(root.querySelector('a.skip-link')?.getAttribute('href')).toBe('#main-content');
    expect(root.querySelector('main#main-content router-outlet')).toBeTruthy();
  });
});
