import {TestBed} from '@angular/core/testing';
import {provideRouter} from '@angular/router';
import {provideTranslateService} from '@ngx-translate/core';
import {LanguageService} from '../../services/language.service';
import {Home} from './home';

describe('Home', () => {
  it('links visitors to booking and treatment information', async () => {
    await TestBed.configureTestingModule({
      imports: [Home],
      providers: [provideRouter([]), provideTranslateService(),
        {provide: LanguageService, useValue: {setPageTitle: vi.fn()}}],
    }).compileComponents();
    const fixture = TestBed.createComponent(Home);
    fixture.detectChanges();
    const root = fixture.nativeElement as HTMLElement;
    expect(root.querySelector('.hero-actions a')?.getAttribute('href')).toBe('/client');
    expect(root.querySelector('.hero-actions a[href="#treatments"]')).toBeTruthy();
    expect(root.querySelectorAll('.treatment-card')).toHaveLength(3);
  });
});
