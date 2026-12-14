import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import Keycloak from 'keycloak-js';
import { AUTH_REDIRECT_URL, DASHBOARD_URL, MY_CLASSES_URL } from '@core/auth/auth';
import { AuthService } from '@core/services/auth/auth.service';

interface PathStep {
  readonly name: string;
  readonly blurb: string;
}

interface ProgressStatus {
  readonly label: string;
  readonly classes: string;
}

interface Audience {
  readonly title: string;
  readonly points: readonly string[];
}

const NOT_STARTED: ProgressStatus = {
  label: 'Not started',
  classes: 'bg-secondary-subtle text-secondary-emphasis',
};
const BUSY: ProgressStatus = { label: 'Busy', classes: 'bg-info-subtle text-info-emphasis' };
const FEEDBACK: ProgressStatus = {
  label: 'Feedback needed',
  classes: 'bg-warning-subtle text-warning-emphasis',
};
const STUCK: ProgressStatus = { label: 'Stuck', classes: 'bg-danger-subtle text-danger-emphasis' };
const TESTING: ProgressStatus = {
  label: 'Testing',
  classes: 'bg-primary-subtle text-primary-emphasis',
};
const REFACTORING: ProgressStatus = {
  label: 'Refactoring',
  classes: 'bg-primary-subtle text-primary-emphasis',
};
const DONE: ProgressStatus = { label: 'Done', classes: 'bg-success-subtle text-success-emphasis' };

@Component({
  imports: [RouterLink],
  selector: 'app-home',
  templateUrl: './home.component.html',
})
export class HomeComponent {
  private readonly keycloak = inject(Keycloak);
  protected readonly auth = inject(AuthService);

  protected readonly DASHBOARD_URL = DASHBOARD_URL;
  protected readonly MY_CLASSES_URL = MY_CLASSES_URL;

  protected readonly sampleCodelabs = [
    { name: 'FizzBuzz', status: DONE },
    { name: 'For Loop', status: REFACTORING },
    { name: 'While Loop', status: FEEDBACK },
    { name: 'Switch Expression', status: NOT_STARTED },
  ];

  protected readonly path: readonly PathStep[] = [
    { name: 'Class', blurb: 'Your group and your coaches, with you from start to finish.' },
    { name: 'Course', blurb: 'A broad topic, like Java, Angular or databases.' },
    { name: 'Module', blurb: 'A chapter within a course.' },
    { name: 'Sub-module', blurb: 'One step at a time: a small, focused part of a module.' },
    {
      name: 'Codelab',
      blurb: 'You get your hands on a keyboard and learn by doing.',
    },
  ];

  protected readonly audiences: readonly Audience[] = [
    {
      title: 'For students',
      points: [
        'See every course, module and codelab of your class easily.',
        'Mark each codelab as you go, from Not Started to Done.',
        'Ask for feedback right on the codelab instead of in a lost chat thread.',
        'Watch modules and courses complete themselves as you finish the work.',
      ],
    },
    {
      title: 'For coaches',
      points: [
        'Build courses from reusable modules, sub-modules and codelabs.',
        'Assign the right courses to each class in a few clicks.',
        "Follow every student's progress at a glance from your dashboard.",
        'Spot who is stuck early and step in before frustration sets in.',
      ],
    },
  ];

  protected readonly statuses: readonly ProgressStatus[] = [
    NOT_STARTED,
    BUSY,
    FEEDBACK,
    STUCK,
    TESTING,
    REFACTORING,
    DONE,
  ];

  login(): void {
    this.keycloak.login({ redirectUri: document.baseURI.replace(/\/$/, '') + AUTH_REDIRECT_URL });
  }

  register(): void {
    this.keycloak.register({ redirectUri: document.baseURI.replace(/\/$/, '') + AUTH_REDIRECT_URL });
  }
}
