import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import Keycloak from 'keycloak-js';
import { LearningModulesService } from '@core/services/modules/learningModulesService';
import { SubModulesService } from '@core/services/subModules/sub-modules.service';
import { DetailsComponent } from './details.component';

// jsdom has no scrollIntoView; the magic-select uses it to keep the active option in view.
Element.prototype.scrollIntoView ??= function () {};

describe('Module DetailsComponent', () => {
  let fixture: ComponentFixture<DetailsComponent>;
  let el: HTMLElement;

  const first = { id: 5, name: 'Streams', codelabCount: 2, position: 1 };
  const second = { id: 6, name: 'Lambdas', codelabCount: 0, position: 2 };
  let children: { id: number; name: string }[] = [];

  const parentSvc = {
    getCurrentLearningModule: vi.fn((id: number) => of({ id, name: 'Basics' })),
    updateLearningModuleName: vi.fn((id: number, request: { name: string }) =>
      of({ id, ...request }),
    ),
  };
  const childSvc = {
    getSubModulesByModule: vi.fn((_parentId: number) => of([...children])),
    getAvailableSubModules: vi.fn((..._args: unknown[]) =>
      of(children.some((c) => c.id === second.id) ? [] : [second]),
    ),
    assignSubModulesToModule: vi.fn((_parentId: number, _ids: number[]) => {
      children.push(second);
      return of([...children]);
    }),
    unassignSubModuleFromModule: vi.fn((_parentId: number, childId: number) => {
      children = children.filter((c) => c.id !== childId);
      return of(undefined);
    }),
  };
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
    Array.from(el.querySelectorAll('a')).find(
      (a) => a.textContent?.trim() === '+ Add new sub-module',
    );

  const create = async () => {
    await TestBed.configureTestingModule({
      imports: [DetailsComponent],
      providers: [
        { provide: LearningModulesService, useValue: parentSvc },
        { provide: SubModulesService, useValue: childSvc },
        { provide: Keycloak, useValue: keycloakMock },
        provideRouter([]),
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(DetailsComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('learningModuleId', '3');
    await render();
  };

  beforeEach(() => {
    vi.clearAllMocks();
    children = [first];
    loginAs('coach');
  });

  it('loads the module of the route id, converted to a number, and shows its type and title', async () => {
    await create();

    expect(parentSvc.getCurrentLearningModule).toHaveBeenCalledExactlyOnceWith(3);
    expect(el.querySelector('app-detail-header .text-uppercase')?.textContent?.trim()).toBe(
      'Module',
    );
    expect(el.querySelector('h1')?.textContent?.trim()).toBe('Basics');
  });

  it('shows an error when the module could not be loaded', async () => {
    parentSvc.getCurrentLearningModule.mockReturnValueOnce(throwError(() => new Error('404')));
    await create();

    expect(el.querySelector('app-detail-header [role="alert"]')?.textContent).toContain(
      'could not be loaded',
    );
  });

  it('lists the associated items', async () => {
    await create();

    expect(childSvc.getSubModulesByModule).toHaveBeenCalledWith(3);
    expect(rowNames()).toEqual([first.name]);
  });

  describe('as a coach', () => {
    it('shows the assign select, the add-new link and the edit button', async () => {
      await create();

      expect(childSvc.getAvailableSubModules).toHaveBeenCalled();
      expect(el.textContent).toContain('Assign existing sub-modules');
      expect(addLink()?.getAttribute('href')).toBe('/sub-modules/module/3/new');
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

      expect(childSvc.assignSubModulesToModule).toHaveBeenCalledExactlyOnceWith(3, [6]);
      expect(rowNames()).toEqual([first.name, second.name]);
    });

    it('asks for confirmation before unassigning, then unassigns and refreshes the listing', async () => {
      await create();

      el.querySelector<HTMLButtonElement>(
        `button[aria-label="Remove ${first.name} from this module"]`,
      )!.click();
      await render();

      expect(el.querySelector('[role="alertdialog"]')?.textContent).toContain(
        `Remove “${first.name}” from this module?`,
      );
      expect(childSvc.unassignSubModuleFromModule).not.toHaveBeenCalled();

      el.querySelector<HTMLButtonElement>('[role="alertdialog"] .btn-danger')!.click();
      await render();

      expect(childSvc.unassignSubModuleFromModule).toHaveBeenCalledExactlyOnceWith(3, first.id);
      expect(el.querySelector('[role="alertdialog"]')).toBeNull();
      expect(rowNames()).toEqual([]);
    });

    it('unassigns nothing when the coach cancels', async () => {
      await create();

      el.querySelector<HTMLButtonElement>(
        `button[aria-label="Remove ${first.name} from this module"]`,
      )!.click();
      await render();
      button('Cancel')!.click();
      await render();

      expect(childSvc.unassignSubModuleFromModule).not.toHaveBeenCalled();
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
      expect(childSvc.getAvailableSubModules).not.toHaveBeenCalled();
      expect(rowNames()).toEqual([first.name]);
    });
  });
});
