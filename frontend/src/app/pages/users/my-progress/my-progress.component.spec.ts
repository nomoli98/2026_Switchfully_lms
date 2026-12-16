import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, Subject, throwError } from 'rxjs';
import { vi } from 'vitest';
import { CodelabProgressStatusEnum } from '@core/enums/codelab-progress-status.enum';
import { StudentProfileResponse } from '@core/dtos/responses/studentProfiles/student-profile.response';
import { CodelabProgressesService } from '@core/services/codelabProgresses/codelab-progresses.service';
import { StudentProfilesService } from '@core/services/studentProfiles/student-profiles.service';
import { MyProgressComponent } from './my-progress.component';

describe('MyProgressComponent', () => {
  let fixture: ComponentFixture<MyProgressComponent>;
  let el: HTMLElement;

  const profile = (percentage: number, running = true): StudentProfileResponse => ({
    id: 4,
    email: 'anna.bauer@lms.be',
    displayName: 'Anna Bauer',
    coach: false,
    currentClass: {
      enrollmentId: 12,
      classId: 10,
      className: 'Java',
      startDate: '2026-09-07',
      endDate: '2027-02-26',
      running,
      done: 0,
      total: 2,
      percentage,
      courses: [
        {
          id: 1,
          name: 'Backend',
          moduleCount: 1,
          done: 0,
          total: 2,
          percentage,
          state: 'IN_PROGRESS',
          lastActivityAt: null,
        },
      ],
      modules: [{ id: 5, name: 'Basics', courseId: 1, done: 0, total: 2, percentage }],
      subModules: [{ id: 7, name: 'Variables', moduleId: 5, done: 0, total: 2, percentage }],
    },
    pastClasses: [],
  });

  const profilesSvc = {
    getMyProfile: vi.fn(() => of(profile(0))),
    getMyCodelabs: vi.fn(() =>
      of([
        {
          id: 100,
          progressId: 50,
          name: 'Hello world',
          status: CodelabProgressStatusEnum.BUSY,
          lastActivityAt: null,
        },
        {
          id: 101,
          progressId: 51,
          name: 'FizzBuzz',
          status: CodelabProgressStatusEnum.NOT_STARTED,
          lastActivityAt: null,
        },
      ]),
    ),
  };
  const progressSvc = { updateCodelabProgressStatus: vi.fn() };

  const settle = async () => {
    await fixture.whenStable();
    fixture.detectChanges();
  };
  const click = async (selector: string) => {
    el.querySelector<HTMLButtonElement>(selector)!.click();
    await settle();
  };
  const selects = () => Array.from(el.querySelectorAll('select'));
  const choose = async (index: number, status: string) => {
    selects()[index].value = status;
    selects()[index].dispatchEvent(new Event('change'));
    await settle();
  };
  const save = () => el.querySelector<HTMLButtonElement>('.btn-primary')!;

  const createAndOpen = async () => {
    await TestBed.configureTestingModule({
      imports: [MyProgressComponent],
      providers: [
        provideRouter([]),
        { provide: StudentProfilesService, useValue: profilesSvc },
        { provide: CodelabProgressesService, useValue: progressSvc },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(MyProgressComponent);
    el = fixture.nativeElement as HTMLElement;
    await settle();
    await click('[data-testid="course-row"] button');
    await click('[data-testid="module-row"] button');
    await click('[data-testid="sub-module-row"] button');
  };

  beforeEach(() => {
    vi.clearAllMocks();
    progressSvc.updateCodelabProgressStatus.mockReturnValue(of({}));
  });

  it('shows a select with the current status and a link for every codelab', async () => {
    await createAndOpen();

    expect(profilesSvc.getMyCodelabs).toHaveBeenCalledExactlyOnceWith(7);
    expect(selects().map((select) => select.value)).toEqual(['BUSY', 'NOT_STARTED']);
    expect(el.querySelector('a[href="/codelabs/100/details"]')?.textContent).toContain(
      'Hello world',
    );
    expect(el.querySelector('[data-testid="comments-link"]')?.getAttribute('href')).toBe(
      '/codelabs/100/details#thread-12',
    );
    expect(save().disabled).toBe(true);
  });

  it('only saves the changed codelabs, after a click on save, then reloads the averages', async () => {
    await createAndOpen();
    profilesSvc.getMyProfile.mockReturnValueOnce(of(profile(50)));

    await choose(0, 'DONE');
    expect(el.textContent).toContain('1 unsaved change');
    expect(progressSvc.updateCodelabProgressStatus).not.toHaveBeenCalled();

    save().click();
    await settle();

    expect(progressSvc.updateCodelabProgressStatus).toHaveBeenCalledExactlyOnceWith(50, {
      statusEnum: 'DONE',
    });
    expect(el.querySelector('[data-testid="class-average"]')?.textContent).toContain('50%');
    expect(selects()[0].value).toBe('DONE');
    expect(el.querySelector('[role="status"]')?.textContent).toContain('Saved');
  });

  it('has nothing to save when the old status is chosen again', async () => {
    await createAndOpen();

    await choose(0, 'DONE');
    await choose(0, 'BUSY');

    expect(save().disabled).toBe(true);
  });

  it('keeps a status that could not be saved, so the student can try again', async () => {
    await createAndOpen();
    progressSvc.updateCodelabProgressStatus.mockImplementation((id: number) =>
      id === 51 ? throwError(() => new Error('500')) : of({}),
    );

    await choose(0, 'DONE');
    await choose(1, 'STUCK');
    save().click();
    await settle();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('could not be saved');
    expect(selects().map((select) => select.value)).toEqual(['DONE', 'STUCK']);

    progressSvc.updateCodelabProgressStatus.mockClear();
    save().click();
    await settle();
    expect(progressSvc.updateCodelabProgressStatus).toHaveBeenCalledExactlyOnceWith(51, {
      statusEnum: 'STUCK',
    });
  });

  it('cannot save twice or change a status while saving', async () => {
    await createAndOpen();
    const answer = new Subject<object>();
    progressSvc.updateCodelabProgressStatus.mockReturnValue(answer);

    await choose(0, 'DONE');
    save().click();
    fixture.detectChanges();

    expect(save().disabled).toBe(true);
    expect(save().textContent).toContain('Saving…');
    expect(selects().every((select) => select.disabled)).toBe(true);

    answer.next({});
    answer.complete();
    await settle();

    expect(selects().some((select) => select.disabled)).toBe(false);
    expect(progressSvc.updateCodelabProgressStatus).toHaveBeenCalledOnce();
  });

  it('does not reload the averages when nothing could be saved', async () => {
    await createAndOpen();
    progressSvc.updateCodelabProgressStatus.mockReturnValue(throwError(() => new Error('409')));

    await choose(0, 'DONE');
    save().click();
    await settle();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('could not be saved');
    expect(profilesSvc.getMyProfile).toHaveBeenCalledOnce();
  });

  it('is read-only while the class has not started', async () => {
    profilesSvc.getMyProfile.mockReturnValueOnce(of(profile(0, false)));
    await createAndOpen();

    expect(selects().length).toBe(0);
    expect(el.querySelector('[data-testid="not-started"]')?.textContent).toContain('7 Sep 2026');
    expect(el.querySelectorAll('[data-testid="codelab-row"]').length).toBe(2);
  });

  it('shows an error when the progress could not be loaded', async () => {
    profilesSvc.getMyProfile.mockReturnValueOnce(throwError(() => new Error('500')));
    TestBed.configureTestingModule({
      imports: [MyProgressComponent],
      providers: [
        provideRouter([]),
        { provide: StudentProfilesService, useValue: profilesSvc },
        { provide: CodelabProgressesService, useValue: progressSvc },
      ],
    });
    fixture = TestBed.createComponent(MyProgressComponent);
    el = fixture.nativeElement as HTMLElement;
    await settle();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('could not be loaded');
  });
});
