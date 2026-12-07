import { Component, ElementRef, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

interface CreateMenuItem {
  label: string;
  link: string;
}

@Component({
  imports: [RouterLink],
  selector: 'app-create-menu',
  templateUrl: './create-menu.component.html',
  host: {
    '(document:click)': 'closeIfOutside($event)',
    '(document:keydown.escape)': 'close()',
  },
})
export class CreateMenuComponent {
  private readonly _host = inject<ElementRef<HTMLElement>>(ElementRef);

  readonly open = signal(false);

  readonly items: CreateMenuItem[] = [
    { label: 'Class', link: '/classes/new' },
    { label: 'Course', link: '/courses/new' },
    { label: 'Module', link: '/modules/new' },
    { label: 'Sub-module', link: '/sub-modules/new' },
    { label: 'Codelab', link: '/codelabs/new' },
  ];

  toggle(): void {
    this.open.update((open) => !open);
  }

  close(): void {
    this.open.set(false);
  }

  closeIfOutside(event: MouseEvent): void {
    if (!this._host.nativeElement.contains(event.target as Node)) {
      this.close();
    }
  }
}
