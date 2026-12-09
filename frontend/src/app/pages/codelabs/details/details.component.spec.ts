import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { firstValueFrom, of, Subject, throwError } from 'rxjs';
import { vi } from 'vitest';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';
import { CodelabResponse } from '@core/dtos/responses/codelabs/codelab.response';
import { routes } from '../codelab.routes';
import { DetailsComponent } from './details.component';

describe('DetailsComponent (codelab)', () => {
  let fixture: ComponentFixture<DetailsComponent>;
  let component: DetailsComponent;
  let el: HTMLElement;

  const helloWorld: CodelabResponse = {
    id: 7,
    name: 'Hello world',
    position: 1,
    subModuleId: 3,
    learningModuleId: 5,
  };
  const codelabsServiceMock = {
    getCurrentCodelab: vi.fn((id: number): ReturnType<CodelabsService['getCurrentCodelab']> =>
      of({ ...helloWorld, id }),
    ),
    updateCodelab: vi.fn((id: number, request: { name: string }) =>
      of({ ...helloWorld, id, ...request }),
    ),
  };

  const heading = () => el.querySelector('h1')?.textContent?.trim();
  const linkTo = (text: string) =>
    Array.from(el.querySelectorAll('a')).find((a) => a.textContent?.includes(text));

  const create = async (codelabId: string | number = '7') => {
    fixture = TestBed.createComponent(DetailsComponent);
    component = fixture.componentInstance;
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('codelabId', codelabId);
    await fixture.whenStable();
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    await TestBed.configureTestingModule({
      imports: [DetailsComponent],
      providers: [provideRouter([]), { provide: CodelabsService, useValue: codelabsServiceMock }],
    }).compileComponents();
  });

  it('loads the codelab of the route id, converted to a number', async () => {
    await create('7');

    expect(codelabsServiceMock.getCurrentCodelab).toHaveBeenCalledExactlyOnceWith(7);
  });

  it('shows the codelab name as an editable title', async () => {
    await create();

    expect(heading()).toBe('Hello world');
    expect(el.querySelector('app-editable-title')).not.toBeNull();
  });

  it('links back to the sub-module of the codelab', async () => {
    await create();

    expect(linkTo('Back to sub-module')?.getAttribute('href')).toBe('/sub-modules/3/details');
  });

  it('links to the edit page of the codelab', async () => {
    await create('7');

    expect(linkTo('Edit codelab')?.getAttribute('href')).toBe('/codelabs/7/edit');
  });

  it('shows a loading placeholder while the codelab is loading', async () => {
    codelabsServiceMock.getCurrentCodelab.mockReturnValueOnce(new Subject<CodelabResponse>());

    // whenStable() would wait for the resource to resolve, so render without waiting.
    fixture = TestBed.createComponent(DetailsComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('codelabId', '7');
    fixture.detectChanges();

    expect(el.querySelector('[aria-busy="true"]')).not.toBeNull();
    expect(el.querySelector('app-editable-title')).toBeNull();
    expect(el.querySelector('[role="alert"]')).toBeNull();
  });

  it('shows an error and no title or edit link when the codelab cannot be loaded', async () => {
    codelabsServiceMock.getCurrentCodelab.mockReturnValueOnce(throwError(() => new Error('404')));

    await create();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain(
      'This codelab could not be loaded.',
    );
    expect(el.querySelector('app-editable-title')).toBeNull();
    expect(linkTo('Edit codelab')).toBeUndefined();
  });

  it('loads the new codelab when the id changes', async () => {
    await create('7');

    fixture.componentRef.setInput('codelabId', '8');
    await fixture.whenStable();

    expect(codelabsServiceMock.getCurrentCodelab).toHaveBeenLastCalledWith(8);
  });

  it('editName sends the new name for the current codelab', async () => {
    await create('7');

    await firstValueFrom(component.editName('Hello Java'));

    expect(codelabsServiceMock.updateCodelab).toHaveBeenCalledExactlyOnceWith(7, {
      name: 'Hello Java',
    });
  });

  it('editName stores the updated codelab returned by the backend', async () => {
    await create('7');

    await firstValueFrom(component.editName('Hello Java'));

    expect(component.codelab.value()).toEqual({ ...helloWorld, name: 'Hello Java' });
  });

  it('renaming through the title updates the page', async () => {
    await create('7');

    el.querySelector<HTMLButtonElement>('button[aria-label="Edit name"]')!.click();
    await fixture.whenStable();
    const input = el.querySelector<HTMLInputElement>('input[aria-label="Name"]')!;
    input.value = 'Hello Java';
    input.dispatchEvent(new Event('input'));
    input.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter' }));
    await fixture.whenStable();

    expect(codelabsServiceMock.updateCodelab).toHaveBeenCalledWith(7, { name: 'Hello Java' });
    expect(heading()).toBe('Hello Java');
  });

  it('keeps the old name when renaming fails', async () => {
    codelabsServiceMock.updateCodelab.mockReturnValueOnce(throwError(() => new Error('400')));
    await create('7');

    el.querySelector<HTMLButtonElement>('button[aria-label="Edit name"]')!.click();
    await fixture.whenStable();
    const input = el.querySelector<HTMLInputElement>('input[aria-label="Name"]')!;
    input.value = 'Hello Java';
    input.dispatchEvent(new Event('input'));
    input.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter' }));
    await fixture.whenStable();

    expect(el.textContent).toContain('Could not save the name. Please try again.');
    expect(component.codelab.value()?.name).toBe('Hello world');
  });

  describe('routing', () => {
    beforeEach(() => {
      TestBed.configureTestingModule({
        providers: [provideRouter(routes, withComponentInputBinding())],
      });
    });

    it(':codelabId/details opens the details page with the id from the URL', async () => {
      const harness = await RouterTestingHarness.create();

      const page = await harness.navigateByUrl('/7/details', DetailsComponent);

      expect(page.codelabId()).toBe(7);
      expect(codelabsServiceMock.getCurrentCodelab).toHaveBeenCalledWith(7);
    });
  });
});
