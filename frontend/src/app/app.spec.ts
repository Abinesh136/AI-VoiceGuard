import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';
import { routes } from './app.routes';

describe('QuickVaani App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter(routes)]
    }).compileComponents();
  });

  it('should create the QuickVaani application shell', () => {
    const fixture = TestBed.createComponent(App);
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should render QuickVaani brand and navigation header links', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('QuickVaani');
    expect(compiled.textContent).toContain('Customer App');
    expect(compiled.textContent).toContain('Delivery Partner');
    expect(compiled.textContent).toContain('AI Ops & ConvoZen');
    expect(compiled.textContent).toContain('Use Case Differences');
  });
});
