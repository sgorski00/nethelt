import { Component, DestroyRef, inject, input, signal } from '@angular/core';
import { Clipboard } from '@angular/cdk/clipboard';

const COPIED_LABEL_MS = 2000;

@Component({
  selector: 'app-copy-field',
  templateUrl: './copy-field.html',
  styleUrl: './copy-field.scss',
})
export class CopyField {
  private readonly clipboard = inject(Clipboard);

  readonly value = input.required<string>();
  protected readonly copied = signal(false);

  private copiedTimeout?: ReturnType<typeof setTimeout>;

  constructor() {
    inject(DestroyRef).onDestroy(() => clearTimeout(this.copiedTimeout));
  }

  protected copy() {
    if (!this.clipboard.copy(this.value())) return;

    this.copied.set(true);
    clearTimeout(this.copiedTimeout);
    this.copiedTimeout = setTimeout(() => this.copied.set(false), COPIED_LABEL_MS);
  }
}
