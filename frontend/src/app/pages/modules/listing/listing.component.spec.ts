import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Mock, vi } from 'vitest';
import { LearningModuleSummaryResponse } from '@core/dtos/responses/learningModules/learning-module-summary.response';
import { ListingComponent } from './listing.component';

describe('ListingComponent', () => {
  let fixture: ComponentFixture<ListingComponent>;
  let el: HTMLElement;
  let removed: Mock<(moduleId: number) => void>;
  let assignRequested: Mock<() => void>;

  const basics: LearningModuleSummaryResponse = {
    id: 1,
    name: 'Basics',
    subModuleCount: 3,
    position: 1,
  };
  const oop: LearningModuleSummaryResponse = { id: 2, name: 'OOP', subModuleCount: 1, position: 2 };

  const cards = () => Array.from(el.querySelectorAll('[data-testid="module-card"]'));
  const cardTitles = () => cards().map((card) => card.querySelector('h3')?.textContent?.trim());
  const buttonIn = (root: Element, label: string) =>
    Array.from(root.querySelectorAll('button')).find((b) => b.textContent?.trim() === label);
  const countBadge = () => el.querySelector('[data-testid="module-count"]')?.textContent?.trim();

  const create = async (
    modules: LearningModuleSummaryResponse[] | undefined,
    canManage = false,
  ) => {
    fixture = TestBed.createComponent(ListingComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('modules', modules);
    fixture.componentRef.setInput('canManage', canManage);
    removed = vi.fn<(moduleId: number) => void>();
    assignRequested = vi.fn<() => void>();
    fixture.componentInstance.remove.subscribe(removed);
    fixture.componentInstance.assignRequested.subscribe(assignRequested);
    await fixture.whenStable();
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ListingComponent],
      providers: [provideRouter([])],
    }).compileComponents();
  });

  it('shows a loading placeholder while the modules are not there yet', async () => {
    await create(undefined);

    expect(el.querySelector('[aria-busy="true"]')).not.toBeNull();
    expect(cards()).toHaveLength(0);
    expect(el.textContent).not.toContain('No module assigned yet.');
  });

  it('shows one row per module, in the order received', async () => {
    await create([basics, oop]);

    expect(cardTitles()).toEqual(['Basics', 'OOP']);
  });

  it('shows the number of modules next to the heading', async () => {
    await create([basics, oop]);

    expect(countBadge()).toBe('2');
  });

  it('shows the position and the number of sub-modules of each module', async () => {
    await create([basics, oop]);

    expect(cards()[0].textContent).toContain('1');
    expect(cards()[0].textContent).toContain('3 sub-modules');
    expect(cards()[1].textContent).toContain('1 sub-module');
    expect(cards()[1].textContent).not.toContain('1 sub-modules');
  });

  it('links each module to its details page', async () => {
    await create([basics]);

    expect(cards()[0].querySelector('a')?.getAttribute('href')).toBe('/modules/1/details');
  });

  it('shows the new list when the input changes', async () => {
    await create([basics]);

    fixture.componentRef.setInput('modules', [basics, oop]);
    await fixture.whenStable();

    expect(cardTitles()).toEqual(['Basics', 'OOP']);
  });

  describe('when the course has no modules', () => {
    it('shows an empty state without a count', async () => {
      await create([]);

      expect(cards()).toHaveLength(0);
      expect(el.textContent).toContain('No module assigned yet.');
      expect(countBadge()).toBeUndefined();
    });

    it('offers to assign the first module to a coach', async () => {
      await create([], true);

      buttonIn(el, 'Assign the first module')!.click();

      expect(assignRequested).toHaveBeenCalledOnce();
    });

    it('offers nothing to someone who cannot manage the course', async () => {
      await create([], false);

      expect(buttonIn(el, 'Assign the first module')).toBeUndefined();
    });
  });

  describe('removing a module', () => {
    it('shows no Remove button when managing is not allowed', async () => {
      await create([basics], false);

      expect(buttonIn(cards()[0], 'Remove')).toBeUndefined();
    });

    it('keeps the Remove button outside of the link', async () => {
      await create([basics], true);

      expect(buttonIn(cards()[0], 'Remove')!.closest('a')).toBeNull();
    });

    it('asks for a confirmation before removing', async () => {
      await create([basics, oop], true);

      buttonIn(cards()[0], 'Remove')!.click();
      await fixture.whenStable();

      expect(cards()[0].textContent).toContain('Remove from course?');
      expect(removed).not.toHaveBeenCalled();
    });

    it('emits the module id when the removal is confirmed', async () => {
      await create([basics, oop], true);

      buttonIn(cards()[1], 'Remove')!.click();
      await fixture.whenStable();
      buttonIn(cards()[1], 'Yes')!.click();
      await fixture.whenStable();

      expect(removed).toHaveBeenCalledExactlyOnceWith(2);
      expect(cards()[1].textContent).not.toContain('Remove from course?');
    });

    it('emits nothing and hides the confirmation when the user answers No', async () => {
      await create([basics], true);

      buttonIn(cards()[0], 'Remove')!.click();
      await fixture.whenStable();
      buttonIn(cards()[0], 'No')!.click();
      await fixture.whenStable();

      expect(removed).not.toHaveBeenCalled();
      expect(buttonIn(cards()[0], 'Remove')).toBeDefined();
    });

    it('only asks for one module at a time', async () => {
      await create([basics, oop], true);

      buttonIn(cards()[0], 'Remove')!.click();
      await fixture.whenStable();
      buttonIn(cards()[1], 'Remove')!.click();
      await fixture.whenStable();

      expect(cards()[0].textContent).not.toContain('Remove from course?');
      expect(cards()[1].textContent).toContain('Remove from course?');
    });

    it('gives each Remove button an accessible name with the module name', async () => {
      await create([basics], true);

      expect(buttonIn(cards()[0], 'Remove')!.getAttribute('aria-label')).toBe(
        'Remove Basics from the course',
      );
    });
  });
});
