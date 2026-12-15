import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ProgressBarComponent } from './progress-bar.component';

describe('ProgressBarComponent', () => {
  let fixture: ComponentFixture<ProgressBarComponent>;
  let el: HTMLElement;

  const render = (percentage: number) => {
    fixture = TestBed.createComponent(ProgressBarComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('percentage', percentage);
    fixture.componentRef.setInput('label', 'Progress in Java');
    fixture.detectChanges();
  };
  const bar = () => el.querySelector<HTMLElement>('.progress-bar')!;

  it('shows the percentage as text and as the width of the bar', () => {
    render(33);

    expect(el.textContent?.trim()).toBe('33%');
    expect(bar().style.width).toBe('33%');
  });

  it('gives its label and value to screen readers', () => {
    render(33);

    const progressbar = el.querySelector('[role="progressbar"]')!;
    expect(progressbar.getAttribute('aria-label')).toBe('Progress in Java');
    expect(progressbar.getAttribute('aria-valuenow')).toBe('33');
  });

  it('is only green when it is complete', () => {
    render(99);
    expect(bar().classList).not.toContain('bg-success');

    render(100);
    expect(bar().classList).toContain('bg-success');
  });
});
