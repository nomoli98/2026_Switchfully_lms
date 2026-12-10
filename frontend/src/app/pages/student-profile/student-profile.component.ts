import { Component, computed, inject, input, numberAttribute } from '@angular/core';
import { Location } from '@angular/common';
import { rxResource } from '@angular/core/rxjs-interop';
import { UserService } from '@core/services/user/user.service';

@Component({
  selector: 'app-student-profile',
  templateUrl: './student-profile.component.html',
})
export class StudentProfileComponent {
  private readonly _userService = inject(UserService);
  private readonly _location = inject(Location);

  readonly userId = input.required({ transform: numberAttribute });

  readonly user = rxResource({
    params: () => this.userId(),
    stream: ({ params: id }) => this._userService.getUserById(id),
  });

  protected readonly initials = computed(() =>
    (this.user.hasValue() ? this.user.value().displayName : '')
      .trim()
      .split(/\s+/)
      .slice(0, 2)
      .map((word) => word.charAt(0).toUpperCase())
      .join(''),
  );

  protected back(): void {
    this._location.back();
  }
}
