import {TestBed} from '@angular/core/testing';
import {provideRouter} from '@angular/router';
import {provideTranslateService} from '@ngx-translate/core';
import {Footer} from './footer';

describe('Footer', () => {
  afterEach(() => vi.restoreAllMocks());

  it('honors reduced motion when scrolling to the top', async () => {
    await TestBed.configureTestingModule({
      imports: [Footer], providers: [provideRouter([]), provideTranslateService()],
    }).compileComponents();
    vi.stubGlobal('matchMedia', vi.fn(() => ({matches: true})));
    const scroll = vi.spyOn(window, 'scrollTo').mockImplementation(() => {});
    const fixture = TestBed.createComponent(Footer);
    fixture.detectChanges();
    (fixture.nativeElement as HTMLElement).querySelector('button')!.click();
    expect(scroll).toHaveBeenCalledWith({top: 0, behavior: 'auto'});
    vi.unstubAllGlobals();
  });
});
