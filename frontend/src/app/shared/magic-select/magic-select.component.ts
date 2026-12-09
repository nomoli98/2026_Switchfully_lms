import {
  Component,
  ElementRef,
  EventEmitter,
  HostListener,
  Input,
  Output,
  ViewChild,
  inject,
} from '@angular/core';
import { ControlValueAccessor, NgControl } from '@angular/forms';

export interface SelectOption<T = unknown> {
  value: T;
  label: string;
  disabled?: boolean;
}

/** Single mode: T | null. Multiple mode: T[] (an empty array shows the placeholder). */
export type SelectValue<T> = T | T[] | null;

let nextId = 0;

/**
 * Bootstrap-styled select with a placeholder that is NOT one of the options.
 *
 * - Single or multiple selection (`[multiple]="true"`: checkboxes, list stays open).
 * - In multiple mode, a "Hide selected" switch filters the list down to
 *   options that are not selected yet.
 * - Works with reactive forms (formControlName / formControl) and ngModel.
 *   Validators.required also fails on an empty array.
 * - Keyboard: Enter / Space / ↑ / ↓ open, ↑ / ↓ move, Home / End jump,
 *   Enter selects (toggles in multiple mode), Esc closes,
 *   Backspace / Delete clears (when closed).
 */
@Component({
  selector: 'app-magic-select',
  standalone: true,
  templateUrl: './magic-select.component.html',
  styleUrl: './magic-select.component.scss',
})
export class MagicSelectComponent<T = unknown> implements ControlValueAccessor {
  /** Options shown in the list. The placeholder is never part of this list. */
  @Input() options: SelectOption<T>[] = [];
  /** Text shown while nothing is selected. */
  @Input() placeholder = 'Select an option';
  /** Optional visible label above the field. */
  @Input() label?: string;
  /** Allows picking several options, shown with checkboxes. Value becomes T[]. */
  @Input()
  set multiple(value: boolean) {
    if (value === this._multiple) return;
    this._multiple = value;
    // Re-shape a value the form wrote before this input arrived.
    this.writeValue(this.lastWritten);
  }
  get multiple(): boolean {
    return this._multiple;
  }
  private _multiple = false;
  private lastWritten: SelectValue<T> = null;
  /** Multiple mode: show the "Hide selected" switch at the top of the list. */
  @Input() showHideSelectedToggle = true;
  /** Multiple mode: whether selected options start hidden from the list. */
  @Input() hideSelected = false;
  @Input() hideSelectedLabel = 'Hide selected';
  /** Multiple mode: how many labels to show in the field before "+N". */
  @Input() maxLabels = 2;
  /** Shows a search box at the top of the list. */
  @Input() searchable = false;
  @Input() searchPlaceholder = 'Search…';
  @Input() noResultsText = 'No results';
  @Input() allSelectedText = 'All options are selected';
  /** Shows a × button that brings the field back to the placeholder. */
  @Input() clearable = true;
  /** Message shown under the field when the control is invalid. */
  @Input() errorMessage = 'This field is required.';
  /** How option values are compared to the current value (useful for objects). */
  @Input() compareWith: (a: T, b: T) => boolean = (a, b) => a === b;

  @Input()
  set disabled(value: boolean) {
    this.setDisabledState(value);
  }

  /** Emits the new value: T | null in single mode, T[] in multiple mode. */
  @Output() selectionChange = new EventEmitter<SelectValue<T>>();

  @ViewChild('trigger', { static: true }) trigger!: ElementRef<HTMLElement>;
  @ViewChild('searchInput') searchInput?: ElementRef<HTMLInputElement>;

  readonly id = `app-select-${nextId++}`;
  readonly listboxId = `${this.id}-listbox`;
  readonly labelId = `${this.id}-label`;

  /** Single mode value. */
  value: T | null = null;
  /** Multiple mode values. */
  values: T[] = [];

  isOpen = false;
  isDisabled = false;
  searchTerm = '';
  activeIndex = -1;
  /** null = follow the `hideSelected` input until the user flips the switch. */
  private hideSelectedOverride: boolean | null = null;

  readonly ngControl = inject(NgControl, { self: true, optional: true });
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);

  private onChange: (value: SelectValue<T>) => void = () => {};
  private onTouched: () => void = () => {};

  constructor() {
    // Registering ourselves this way (instead of NG_VALUE_ACCESSOR) gives us
    // access to the control's validation state for the invalid styling.
    if (this.ngControl) {
      this.ngControl.valueAccessor = this;
    }
  }

  // ---------- derived state ----------

  get hideSelectedActive(): boolean {
    return this.multiple && (this.hideSelectedOverride ?? this.hideSelected);
  }

  get hasValue(): boolean {
    return this.multiple ? this.values.length > 0 : this.value !== null && this.value !== undefined;
  }

  get selectedOptions(): SelectOption<T>[] {
    if (this.multiple) {
      return this.options.filter((o) => this.values.some((v) => this.compareWith(o.value, v)));
    }
    const o = this.selectedOption;
    return o ? [o] : [];
  }

  get selectedOption(): SelectOption<T> | undefined {
    if (this.multiple || !this.hasValue) return undefined;
    return this.options.find((o) => this.compareWith(o.value, this.value as T));
  }

  /** Text shown in the field, e.g. "Java, Spring Boot +2". */
  get displayText(): string {
    const selected = this.selectedOptions;
    if (!this.multiple) return selected[0]?.label ?? '';
    const shown = selected
      .slice(0, this.maxLabels)
      .map((o) => o.label)
      .join(', ');
    const rest = selected.length - this.maxLabels;
    return rest > 0 ? `${shown} +${rest}` : shown;
  }

  get filteredOptions(): SelectOption<T>[] {
    const term = this.searchTerm.trim().toLowerCase();
    return this.options.filter(
      (o) =>
        (!term || o.label.toLowerCase().includes(term)) &&
        !(this.hideSelectedActive && this.isSelected(o)),
    );
  }

  /** Message for an empty list: everything hidden because it is selected, or no match. */
  get emptyText(): string {
    return this.hideSelectedActive && !this.searchTerm.trim() && this.hasValue
      ? this.allSelectedText
      : this.noResultsText;
  }

  get showInvalid(): boolean {
    const c = this.ngControl;
    return !!c && !!c.invalid && (!!c.touched || !!c.dirty);
  }

  get activeOptionId(): string | null {
    return this.isOpen && this.activeIndex >= 0 ? this.optionId(this.activeIndex) : null;
  }

  optionId(index: number): string {
    return `${this.id}-option-${index}`;
  }

  isSelected(option: SelectOption<T>): boolean {
    if (this.multiple) return this.values.some((v) => this.compareWith(option.value, v));
    return this.hasValue && this.compareWith(option.value, this.value as T);
  }

  // ---------- open / close ----------

  toggle(): void {
    this.isOpen ? this.close(true) : this.open();
  }

  open(): void {
    if (this.isDisabled || this.isOpen) return;
    this.isOpen = true;
    this.searchTerm = '';
    const selectedIndex = this.filteredOptions.findIndex((o) => this.isSelected(o));
    this.activeIndex = selectedIndex >= 0 ? selectedIndex : this.firstEnabledIndex();

    setTimeout(() => {
      this.searchInput?.nativeElement.focus();
      this.scrollActiveIntoView();
    });
  }

  close(focusTrigger = false): void {
    if (!this.isOpen) return;
    this.isOpen = false;
    this.searchTerm = '';
    this.activeIndex = -1;
    this.onTouched();
    if (focusTrigger) this.trigger.nativeElement.focus();
  }

  // ---------- selection ----------

  select(option: SelectOption<T>): void {
    if (option.disabled || this.isDisabled) return;

    if (!this.multiple) {
      this.value = option.value;
      this.emit(this.value);
      this.close(true);
      return;
    }

    // Multiple: toggle and keep the list open.
    this.values = this.isSelected(option)
      ? this.values.filter((v) => !this.compareWith(option.value, v))
      : [...this.values, option.value];
    this.emit([...this.values]);

    // With "Hide selected" on, the option just picked leaves the list:
    // keep the highlight on a sensible neighbour.
    const count = this.filteredOptions.length;
    if (this.activeIndex >= count) this.activeIndex = count - 1;
    if (this.filteredOptions[this.activeIndex]?.disabled) this.moveActive(1);
  }

  toggleHideSelected(): void {
    this.hideSelectedOverride = !this.hideSelectedActive;
    this.activeIndex = this.firstEnabledIndex();
    // Keep keyboard focus inside the list area.
    setTimeout(() => (this.searchInput?.nativeElement ?? this.trigger.nativeElement).focus());
  }

  clear(event?: Event): void {
    event?.stopPropagation();
    if (this.isDisabled || !this.hasValue) return;
    if (this.multiple) {
      this.values = [];
      this.emit([]);
    } else {
      this.value = null;
      this.emit(null);
    }
    this.onTouched();
    this.close();
    this.trigger.nativeElement.focus();
  }

  onSearch(term: string): void {
    this.searchTerm = term;
    this.activeIndex = this.firstEnabledIndex();
  }

  onHover(index: number, option: SelectOption<T>): void {
    if (!option.disabled) this.activeIndex = index;
  }

  onTriggerBlur(): void {
    if (!this.isOpen) this.onTouched();
  }

  private emit(value: SelectValue<T>): void {
    this.onChange(value);
    this.selectionChange.emit(value);
  }

  // ---------- keyboard ----------

  onKeydown(event: KeyboardEvent): void {
    if (this.isDisabled) return;

    if (!this.isOpen) {
      switch (event.key) {
        case 'Enter':
        case ' ':
        case 'ArrowDown':
        case 'ArrowUp':
          event.preventDefault();
          this.open();
          break;
        case 'Backspace':
        case 'Delete':
          if (this.clearable && this.hasValue) {
            event.preventDefault();
            this.clear();
          }
          break;
      }
      return;
    }

    switch (event.key) {
      case 'ArrowDown':
        event.preventDefault();
        this.moveActive(1);
        break;
      case 'ArrowUp':
        event.preventDefault();
        this.moveActive(-1);
        break;
      case 'Home':
        if (!this.searchable) {
          event.preventDefault();
          this.activeIndex = this.firstEnabledIndex();
          this.scrollActiveIntoView();
        }
        break;
      case 'End':
        if (!this.searchable) {
          event.preventDefault();
          this.activeIndex = this.lastEnabledIndex();
          this.scrollActiveIntoView();
        }
        break;
      case ' ':
        if (this.searchable) break; // let the user type spaces in the search box
        event.preventDefault();
        this.selectActive();
        break;
      case 'Enter':
        event.preventDefault();
        this.selectActive();
        break;
      case 'Escape':
        event.preventDefault();
        this.close(true);
        break;
      case 'Tab':
        this.close(this.searchable);
        break;
    }
  }

  @HostListener('document:mousedown', ['$event'])
  onDocumentMousedown(event: MouseEvent): void {
    if (this.isOpen && !this.host.nativeElement.contains(event.target as Node)) {
      this.close();
    }
  }

  private selectActive(): void {
    const option = this.filteredOptions[this.activeIndex];
    if (option) this.select(option);
  }

  private moveActive(step: 1 | -1): void {
    const opts = this.filteredOptions;
    if (!opts.length) {
      this.activeIndex = -1;
      return;
    }
    let i = this.activeIndex < 0 ? (step === 1 ? -1 : 0) : this.activeIndex;
    for (let n = 0; n < opts.length; n++) {
      i = (i + step + opts.length) % opts.length;
      if (!opts[i].disabled) {
        this.activeIndex = i;
        this.scrollActiveIntoView();
        return;
      }
    }
  }

  private firstEnabledIndex(): number {
    return this.filteredOptions.findIndex((o) => !o.disabled);
  }

  private lastEnabledIndex(): number {
    const opts = this.filteredOptions;
    for (let i = opts.length - 1; i >= 0; i--) {
      if (!opts[i].disabled) return i;
    }
    return -1;
  }

  private scrollActiveIntoView(): void {
    setTimeout(() => {
      const id = this.activeOptionId;
      if (!id) return;
      this.host.nativeElement
        .querySelector<HTMLElement>(`#${id}`)
        ?.scrollIntoView({ block: 'nearest' });
    });
  }

  // ---------- ControlValueAccessor ----------

  writeValue(value: SelectValue<T>): void {
    this.lastWritten = value;
    if (this.multiple) {
      this.values = Array.isArray(value) ? [...value] : value == null ? [] : [value];
    } else {
      this.value = Array.isArray(value) ? (value[0] ?? null) : (value ?? null);
    }
  }

  registerOnChange(fn: (value: SelectValue<T>) => void): void {
    this.onChange = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.onTouched = fn;
  }

  setDisabledState(isDisabled: boolean): void {
    this.isDisabled = isDisabled;
    if (isDisabled) this.close();
  }
}
