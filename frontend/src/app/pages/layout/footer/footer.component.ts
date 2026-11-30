import { Component, HostListener, signal } from '@angular/core';

@Component({
  selector: 'app-footer',
  standalone: true,
  templateUrl: './footer.component.html',
  styleUrl: './footer.component.css',
})
export class FooterComponent {
  hidden = signal(false);
  private lastScrollY = 0;
  private readonly threshold = 10;

  @HostListener('window:scroll')
  onScroll() {
    const currentY = window.scrollY;
    const atBottom = window.innerHeight + currentY >= document.documentElement.scrollHeight - 5;

    if (currentY < 80 || atBottom) {
      // Show at the top and when the user reaches the end of the page
      this.hidden.set(false);
    } else if (Math.abs(currentY - this.lastScrollY) > this.threshold) {
      // Scrolling down → hide, scrolling up → show
      this.hidden.set(currentY > this.lastScrollY);
    }

    this.lastScrollY = currentY;
  }
}
