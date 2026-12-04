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
    { label: 'Class', link: '/class/new' },
    { label: 'Course', link: '/course/new' },
    { label: 'Module', link: '/module/new' },
    { label: 'Sub-module', link: '/sub-module/new' },
    { label: 'Codelab', link: '/codelab/new' },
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
