import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import Keycloak from 'keycloak-js';
import { UserService } from '@core/services/user/user.service';
import { EditComponent } from './edit.component';

describe('EditComponent', () => {
  let fixture: ComponentFixture<EditComponent>;
  let component: EditComponent;
  let el: HTMLElement;

  const anna = { id: 1, email: 'anna@example.com', displayName: 'Anna' };
  const userServiceMock = {
    getCurrentUser: vi.fn(() => of(anna)),
    updateDisplayName: vi.fn(() => of({ ...anna, displayName: 'Anna B' })),
  };
  const routerMock = { navigateByUrl: vi.fn() };
  const keycloakMock = { login: vi.fn() };

  beforeEach(async () => {
    vi.clearAllMocks();
    await TestBed.configureTestingModule({
      imports: [EditComponent],
      providers: [
        { provide: UserService, useValue: userServiceMock },
        { provide: Router, useValue: routerMock },
        { provide: Keycloak, useValue: keycloakMock },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(EditComponent);
    component = fixture.componentInstance;
    el = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  });

  const button = (label: string) =>
    Array.from(el.querySelectorAll('button')).find((b) => b.textContent?.trim() === label);

  it('shows the current user in an editable form', () => {
    expect(el.querySelector<HTMLInputElement>('#displayName')!.readOnly).toBe(false);
  });

  it('saves the display name, then goes back to the profile', () => {
    component.save('Anna B');

    expect(userServiceMock.updateDisplayName).toHaveBeenCalledWith({ displayName: 'Anna B' });
    expect(routerMock.navigateByUrl).toHaveBeenCalledWith('/user/display');
  });

  it('goes back to the profile without saving on cancel', () => {
    button('Cancel')!.click();

    expect(userServiceMock.updateDisplayName).not.toHaveBeenCalled();
    expect(routerMock.navigateByUrl).toHaveBeenCalledWith('/user/display');
  });

  it('asks Keycloak to update the password, then come back to the profile', () => {
    button('Change password')!.click();

    expect(keycloakMock.login).toHaveBeenCalledWith({
      action: 'UPDATE_PASSWORD',
      redirectUri: window.location.origin + '/user/display',
    });
  });
});
