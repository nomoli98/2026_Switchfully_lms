import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { Observable, of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { AssignSelectComponent } from './assign-select.component';

// jsdom has no scrollIntoView; the magic-select uses it to keep the active option in view.
Element.prototype.scrollIntoView ??= function () {};

describe('AssignSelectComponent', () => {
  let fixture: ComponentFixture<AssignSelectComponent>;
  let el: HTMLElement;
  let assign: ReturnType<typeof vi.fn<(ids: number[]) => Observable<unknown>>>;
  let assigned: ReturnType<typeof vi.fn<() => void>>;

  const render = async () => {
    fixture.detectChanges();
    await fixture.whenStable();
  };
  const assignButton = () =>
    Array.from(el.querySelectorAll('button')).find((b) =>
      b.textContent?.trim().startsWith('Assign'),
    )!;
  const openSelect = async () => {
    el.querySelector<HTMLElement>('[role="combobox"]')!.click();
    await render();
  };
  const pick = async (label: string) => {
    Array.from(el.querySelectorAll<HTMLElement>('[role="option"]'))
      .find((o) => o.textContent?.trim() === label)!
      .click();
    await render();
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [AssignSelectComponent] }).compileComponents();
    fixture = TestBed.createComponent(AssignSelectComponent<number>);
    el = fixture.nativeElement as HTMLElement;
    assign = vi.fn((_ids: number[]): Observable<unknown> => of(undefined));
    assigned = vi.fn<() => void>();
    fixture.componentInstance.assigned.subscribe(assigned);
    fixture.componentRef.setInput('placeholder', 'Assign existing courses');
    fixture.componentRef.setInput('itemsLabel', 'courses');
    fixture.componentRef.setInput('options', [
      { value: 5, label: 'Java' },
      { value: 6, label: 'Angular' },
    ]);
    fixture.componentRef.setInput('assign', assign);
    await render();
  });

  it('shows the placeholder and a disabled Assign button while nothing is selected', () => {
    expect(el.textContent).toContain('Assign existing courses');
    expect(assignButton().disabled).toBe(true);
  });

  it('shows the number of selected items on the button', async () => {
    await openSelect();
    await pick('Java');
    await pick('Angular');

    expect(assignButton().textContent?.replace(/\s+/g, ' ').trim()).toBe('Assign (2)');
    expect(assignButton().disabled).toBe(false);
  });

  it('saves the selected ids, clears the selection and emits assigned', async () => {
    await openSelect();
    await pick('Angular');

    assignButton().click();
    await render();

    expect(assign).toHaveBeenCalledExactlyOnceWith([6]);
    expect(assigned).toHaveBeenCalledOnce();
    expect(assignButton().disabled).toBe(true);
  });

  it('keeps the selection and shows a conflict message on a 409', async () => {
    assign.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 409 })));
    await openSelect();
    await pick('Java');

    assignButton().click();
    await render();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('already assigned');
    expect(assigned).not.toHaveBeenCalled();
    expect(assignButton().disabled).toBe(false);
  });

  it('shows a generic message on other errors', async () => {
    assign.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 500 })));
    await openSelect();
    await pick('Java');

    assignButton().click();
    await render();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain(
      'The courses could not be assigned',
    );
  });

  it('explains an empty list', async () => {
    fixture.componentRef.setInput('options', []);
    fixture.componentRef.setInput('allAssignedText', 'All courses are already in this class');
    await render();
    await openSelect();

    expect(el.textContent).toContain('All courses are already in this class');
  });

});

describe('AssignSelectComponent with text ids (coaches)', () => {
  it('saves Keycloak ids and does not let an already assigned option be picked', async () => {
    await TestBed.configureTestingModule({ imports: [AssignSelectComponent] }).compileComponents();
    const fixture = TestBed.createComponent(AssignSelectComponent<string>);
    const el = fixture.nativeElement as HTMLElement;
    const assign = vi.fn((_ids: string[]): Observable<unknown> => of(undefined));
    const render = async () => {
      fixture.detectChanges();
      await fixture.whenStable();
    };
    const option = (label: string) =>
      Array.from(el.querySelectorAll<HTMLElement>('[role="option"]')).find(
        (o) => o.textContent?.trim() === label,
      )!;
    fixture.componentRef.setInput('placeholder', 'Add coaches');
    fixture.componentRef.setInput('itemsLabel', 'coaches');
    fixture.componentRef.setInput('options', [
      { value: 'kc-carl', label: 'Coach Carl', disabled: true },
      { value: 'kc-dana', label: 'Dana' },
    ]);
    fixture.componentRef.setInput('assign', assign);
    await render();

    el.querySelector<HTMLElement>('[role="combobox"]')!.click();
    await render();
    expect(option('Coach Carl').getAttribute('aria-disabled')).toBe('true');
    option('Coach Carl').click();
    option('Dana').click();
    await render();
    Array.from(el.querySelectorAll('button'))
      .find((b) => b.textContent?.trim().startsWith('Assign'))!
      .click();
    await render();

    expect(assign).toHaveBeenCalledExactlyOnceWith(['kc-dana']);
  });
});
