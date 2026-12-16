import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';
import { vi } from 'vitest';
import Keycloak from 'keycloak-js';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { CodelabsService } from '@core/services/codelabs/codelabs.service';
import { StudentProfilesService } from '@core/services/studentProfiles/student-profiles.service';
import { CodelabProgressesService } from '@core/services/codelabProgresses/codelab-progresses.service';
import { DetailsComponent } from './details.component';

// jsdom has no scrollIntoView; the magic-select uses it to keep the active option in view.
Element.prototype.scrollIntoView ??= function () {};

describe('Sub-module DetailsComponent', () => {
  let fixture: ComponentFixture<DetailsComponent>;
  let el: HTMLElement;

  const first = { id: 5, name: 'Hello world', position: 1 };
  const second = { id: 6, name: 'FizzBuzz', position: 2 };
  let children: { id: number; name: string }[] = [];

  const parentSvc = {
    getCurrentSubModule: vi.fn((id: number) => of({ id, name: 'Streams' })),
    updateSubModuleName: vi.fn((id: number, request: { name: string }) => of({ id, ...request })),
  };
  const childSvc = {
    getCodelabsBySubModule: vi.fn((_parentId: number) => of([...children])),
    getAvailableCodelabs: vi.fn((..._args: unknown[]) =>
      of(children.some((c) => c.id === second.id) ? [] : [second]),
    ),
    assignCodelabsToSubModule: vi.fn((_parentId: number, _ids: number[]) => {
      children.push(second);
      return of([...children]);
    }),
    unassignCodelabFromSubModule: vi.fn((_parentId: number, childId: number) => {
      children = children.filter((c) => c.id !== childId);
      return of(undefined);
    }),
  };
  const statuses = [
    { id: 5, progressId: 50, name: 'Hello world', status: 'BUSY', lastActivityAt: null },
    { id: 7, progressId: 70, name: 'FizzBuzz', status: 'NOT_STARTED', lastActivityAt: null },
  ];
  const profileIn = (subModuleId: number, running = true) => ({
    id: 4,
    currentClass: { enrollmentId: 12, running, subModules: [{ id: subModuleId }] },
  });
  const profilesSvc = {
    getMyProfile: vi.fn((): Observable<unknown> => of({ id: 4, currentClass: null })),
    getMyCodelabs: vi.fn(() => of(statuses)),
  };
  const progressSvc = { updateCodelabProgressStatus: vi.fn(() => of({})) };
  const keycloakMock = { tokenParsed: { realm_access: { roles: ['coach'] } } };
  const loginAs = (role: string) =>
    (keycloakMock.tokenParsed = { realm_access: { roles: [role] } });

  const render = async () => {
    fixture.detectChanges();
    await fixture.whenStable();
  };
  const rowNames = () =>
    Array.from(el.querySelectorAll('[data-testid="item-row"] h3')).map((h) =>
      h.textContent?.trim(),
    );
  const button = (label: string) =>
    Array.from(el.querySelectorAll('button')).find((b) =>
      b.textContent?.replace(/\s+/g, ' ').trim().startsWith(label),
    );
  const addLink = () =>
    Array.from(el.querySelectorAll('a')).find((a) => a.textContent?.trim() === '+ Add new codelab');

  const create = async () => {
    await TestBed.configureTestingModule({
      imports: [DetailsComponent],
      providers: [
        { provide: SubModulesService, useValue: parentSvc },
        { provide: CodelabsService, useValue: childSvc },
        { provide: StudentProfilesService, useValue: profilesSvc },
        { provide: CodelabProgressesService, useValue: progressSvc },
        { provide: Keycloak, useValue: keycloakMock },
        provideRouter([]),
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(DetailsComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('subModuleId', '3');
    await render();
  };

  beforeEach(() => {
    vi.clearAllMocks();
    children = [first];
    loginAs('coach');
  });

  it('loads the sub-module of the route id, converted to a number, and shows its type and title', async () => {
    await create();

    expect(parentSvc.getCurrentSubModule).toHaveBeenCalledExactlyOnceWith(3);
    expect(el.querySelector('app-detail-header .text-uppercase')?.textContent?.trim()).toBe(
      'Sub-module',
    );
    expect(el.querySelector('h1')?.textContent?.trim()).toBe('Streams');
  });

  it('shows an error when the sub-module could not be loaded', async () => {
    parentSvc.getCurrentSubModule.mockReturnValueOnce(throwError(() => new Error('404')));
    await create();

    expect(el.querySelector('app-detail-header [role="alert"]')?.textContent).toContain(
      'could not be loaded',
    );
  });

  it('lists the associated items', async () => {
    await create();

    expect(childSvc.getCodelabsBySubModule).toHaveBeenCalledWith(3);
    expect(rowNames()).toEqual([first.name]);
  });

  describe('as a coach', () => {
    it('shows the assign select, the add-new link and the edit button', async () => {
      await create();

      expect(childSvc.getAvailableCodelabs).toHaveBeenCalled();
      expect(el.textContent).toContain('Assign existing codelabs');
      expect(addLink()?.getAttribute('href')).toBe('/codelabs/sub-module/3/new');
      expect(el.querySelector('button[aria-label="Edit name"]')).not.toBeNull();
    });

    it('assigns the selected items and shows them in the listing', async () => {
      await create();

      el.querySelector<HTMLElement>('app-assign-select [role="combobox"]')!.click();
      await render();
      Array.from(el.querySelectorAll<HTMLElement>('[role="option"]'))
        .find((o) => o.textContent?.trim() === second.name)!
        .click();
      await render();
      button('Assign')!.click();
      await render();

      expect(childSvc.assignCodelabsToSubModule).toHaveBeenCalledExactlyOnceWith(3, [6]);
      expect(rowNames()).toEqual([first.name, second.name]);
    });

    it('asks for confirmation before unassigning, then unassigns and refreshes the listing', async () => {
      await create();

      el.querySelector<HTMLButtonElement>(
        `button[aria-label="Remove ${first.name} from this sub-module"]`,
      )!.click();
      await render();

      expect(el.querySelector('[role="alertdialog"]')?.textContent).toContain(
        `Remove “${first.name}” from this sub-module?`,
      );
      expect(childSvc.unassignCodelabFromSubModule).not.toHaveBeenCalled();

      el.querySelector<HTMLButtonElement>('[role="alertdialog"] .btn-danger')!.click();
      await render();

      expect(childSvc.unassignCodelabFromSubModule).toHaveBeenCalledExactlyOnceWith(3, first.id);
      expect(el.querySelector('[role="alertdialog"]')).toBeNull();
      expect(rowNames()).toEqual([]);
    });

    it('unassigns nothing when the coach cancels', async () => {
      await create();

      el.querySelector<HTMLButtonElement>(
        `button[aria-label="Remove ${first.name} from this sub-module"]`,
      )!.click();
      await render();
      button('Cancel')!.click();
      await render();

      expect(childSvc.unassignCodelabFromSubModule).not.toHaveBeenCalled();
      expect(rowNames()).toEqual([first.name]);
    });
  });

  describe('as a student', () => {
    beforeEach(() => loginAs('student'));

    it('only shows the title and the listing, read-only', async () => {
      await create();

      expect(el.querySelector('app-assign-select')).toBeNull();
      expect(addLink()).toBeUndefined();
      expect(el.querySelector('button[aria-label="Edit name"]')).toBeNull();
      expect(el.querySelector('button.btn-outline-danger')).toBeNull();
      expect(childSvc.getAvailableCodelabs).not.toHaveBeenCalled();
      expect(rowNames()).toEqual([first.name]);
    });

    it('keeps the read-only listing when the profile could not be loaded', async () => {
      profilesSvc.getMyProfile.mockReturnValueOnce(throwError(() => new Error('500')));
      await create();

      expect(rowNames()).toEqual([first.name]);
    });

    it('saves the changed statuses when the sub-module is in their class', async () => {
      profilesSvc.getMyProfile.mockReturnValueOnce(of(profileIn(3)));
      await create();

      expect(el.querySelector('app-item-listing')).toBeNull();
      const selects = el.querySelectorAll('select');
      expect(Array.from(selects).map((select) => select.value)).toEqual(['BUSY', 'NOT_STARTED']);

      selects[0].value = 'DONE';
      selects[0].dispatchEvent(new Event('change'));
      await render();
      button('Save')!.click();
      await render();

      expect(progressSvc.updateCodelabProgressStatus).toHaveBeenCalledExactlyOnceWith(50, {
        statusEnum: 'DONE',
      });
      expect(el.textContent).toContain('Saved');
    });

    it('shows the statuses read-only when the class is not running', async () => {
      profilesSvc.getMyProfile.mockReturnValueOnce(of(profileIn(3, false)));
      await create();

      expect(el.querySelector('select')).toBeNull();
      expect(el.querySelector('[data-testid="my-statuses"]')?.textContent).toContain('Busy');
    });
  });
});
