import { Component, type ElementRef, computed, effect, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatTooltipModule } from '@angular/material/tooltip';
import { AssistantReply } from './assistant-reply';
import { AssistantService } from './assistant.service';

const EXAMPLES = [
  'Who was the customer that bought about 1 month ago 10 units of Noctua NF-A12x25 from us?',
  'Which of our items uses a 120 mm x 25 mm 12V fan?',
  'Find me a white computer case that was sold in the past week.',
  'Which 5 customers spent the most this year?',
  'Open the unpaid invoices from the last 30 days.',
];

/** The AI assistant chat, shown in the slide-out panel on the right. */
@Component({
  selector: 'app-assistant-panel',
  imports: [FormsModule, MatButtonModule, MatIconModule, MatProgressBarModule, MatTooltipModule, AssistantReply],
  template: `
    <header class="header">
      <mat-icon class="header-icon">auto_awesome</mat-icon>
      <div class="header-text">
        <h2>Assistant</h2>
        <div class="status" [class.bad]="statusProblem()">
          <span class="dot"></span>
          {{ statusText() }}
        </div>
      </div>
      <span class="spacer"></span>
      <button mat-icon-button matTooltip="New conversation" (click)="assistant.clear()"
              [disabled]="assistant.busy() || !assistant.messages().length">
        <mat-icon>delete_sweep</mat-icon>
      </button>
      <button mat-icon-button matTooltip="Close" (click)="assistant.open.set(false)">
        <mat-icon>close</mat-icon>
      </button>
    </header>

    <div class="messages" #scroller aria-live="polite">
      @if (!assistant.messages().length) {
        <div class="intro">
          <p>
            Ask about products, customers, sales, suppliers or stock in plain English. Answers come from a
            Qwen model running on this computer; it can only read the shop's data, never change it.
          </p>
          <div class="examples-label">Try one of these</div>
          @for (example of examples; track example) {
            <button class="example" type="button" (click)="ask(example)" [disabled]="assistant.busy()">
              {{ example }}
            </button>
          }
        </div>
      }

      @for (message of assistant.messages(); track $index) {
        @if (message.role === 'user') {
          <div class="user-message">{{ message.text }}</div>
        } @else if (message.response) {
          <app-assistant-reply class="reply" [response]="message.response" />
        } @else {
          <div class="error-message">
            <mat-icon>error</mat-icon>
            <span>{{ message.text }}</span>
          </div>
        }
      }

      @if (assistant.busy()) {
        <div class="thinking">
          <mat-progress-bar mode="indeterminate" />
          <div class="thinking-text">
            Thinking… {{ elapsed() }} s
            <span class="hint">A local model usually needs 10–45 seconds.</span>
          </div>
        </div>
      }
    </div>

    <form class="composer" (ngSubmit)="ask(question())">
      <textarea
        name="question"
        rows="2"
        placeholder="Ask a question…"
        aria-label="Question for the assistant"
        maxlength="1000"
        [ngModel]="question()"
        (ngModelChange)="question.set($event)"
        (keydown.enter)="onEnter($event)"
      ></textarea>
      <button mat-icon-button type="submit" matTooltip="Ask" [disabled]="assistant.busy() || !question().trim()">
        <mat-icon>send</mat-icon>
      </button>
    </form>
  `,
  styles: `
    :host { display: flex; flex-direction: column; height: 100%; background: var(--mat-sys-surface-container-low); }
    .header {
      display: flex; align-items: center; gap: 8px; padding: 8px 4px 8px 16px;
      border-bottom: 1px solid var(--mat-sys-outline-variant); background: var(--mat-sys-surface);
    }
    .header-icon { color: var(--mat-sys-primary); }
    h2 { margin: 0; font: var(--mat-sys-title-medium); }
    .spacer { flex: 1; }
    .status { display: flex; align-items: center; gap: 6px; font: var(--mat-sys-body-small); color: var(--mat-sys-on-surface-variant); }
    .dot { width: 8px; height: 8px; border-radius: 50%; background: #1b7f3b; }
    .status.bad .dot { background: var(--mat-sys-error); }
    .messages { position: relative; flex: 1; overflow-y: auto; padding: 16px; display: flex; flex-direction: column; gap: 14px; }
    .intro p { margin: 0 0 16px; color: var(--mat-sys-on-surface-variant); line-height: 1.45; }
    .examples-label { font: var(--mat-sys-label-medium); color: var(--mat-sys-on-surface-variant); margin-bottom: 8px; }
    .example {
      display: block; width: 100%; text-align: left; margin-bottom: 8px; padding: 10px 12px; cursor: pointer;
      font: var(--mat-sys-body-medium); color: var(--mat-sys-on-surface);
      background: var(--mat-sys-surface); border: 1px solid var(--mat-sys-outline-variant); border-radius: 8px;
    }
    .example:hover:not(:disabled), .example:focus-visible { border-color: var(--mat-sys-primary); background: var(--mat-sys-surface-container-high); }
    .user-message {
      align-self: flex-end; max-width: 85%; padding: 8px 12px; border-radius: 12px 12px 2px 12px;
      background: var(--mat-sys-primary); color: var(--mat-sys-on-primary); white-space: pre-wrap;
    }
    .reply { align-self: stretch; }
    .error-message {
      display: flex; gap: 8px; align-items: flex-start; padding: 10px 12px; border-radius: 8px;
      background: var(--mat-sys-error-container); color: var(--mat-sys-on-error-container);
    }
    .thinking-text { margin-top: 6px; font: var(--mat-sys-body-small); color: var(--mat-sys-on-surface-variant); }
    .hint { display: block; }
    .composer {
      display: flex; align-items: flex-end; gap: 4px; padding: 10px 8px 10px 16px;
      border-top: 1px solid var(--mat-sys-outline-variant); background: var(--mat-sys-surface);
    }
    textarea {
      flex: 1; resize: none; border: 1px solid var(--mat-sys-outline); border-radius: 8px; padding: 8px 10px;
      font: var(--mat-sys-body-medium); color: var(--mat-sys-on-surface); background: var(--mat-sys-surface);
    }
    textarea:focus { outline: 2px solid var(--mat-sys-primary); outline-offset: -1px; border-color: transparent; }
  `,
})
export class AssistantPanel {
  protected readonly assistant = inject(AssistantService);
  protected readonly examples = EXAMPLES;
  protected readonly question = signal('');
  protected readonly elapsed = signal(0);

  private readonly scroller = viewChild.required<ElementRef<HTMLElement>>('scroller');

  protected readonly statusProblem = computed(() => {
    const status = this.assistant.status();
    return !!status && (!status.reachable || !status.modelAvailable);
  });

  protected readonly statusText = computed(() => {
    const status = this.assistant.status();
    if (!status) return 'Local model';
    if (!status.reachable) return 'Ollama is not running';
    if (!status.modelAvailable) return `${status.model} is not installed in Ollama`;
    return `${status.model} · local`;
  });

  constructor() {
    // Count the seconds while the model works.
    effect((onCleanup) => {
      if (!this.assistant.busy()) return;
      this.elapsed.set(0);
      const timer = setInterval(() => this.elapsed.update((s) => s + 1), 1000);
      onCleanup(() => clearInterval(timer));
    });
    // Scroll the latest question to the top, so its answer is read from the start.
    effect(() => {
      this.assistant.messages();
      this.assistant.busy();
      const element = this.scroller().nativeElement;
      setTimeout(() => {
        const questions = element.querySelectorAll('.user-message');
        const last = questions[questions.length - 1] as HTMLElement | undefined;
        // Scroll only the message list (scrollIntoView would also scroll the page behind it).
        if (last) element.scrollTo({ top: last.offsetTop - 12, behavior: 'smooth' });
      });
    });
  }

  protected ask(text: string): void {
    if (!text.trim() || this.assistant.busy()) return;
    this.assistant.ask(text);
    this.question.set('');
  }

  /** Enter sends, Shift+Enter starts a new line. */
  protected onEnter(event: Event): void {
    const key = event as KeyboardEvent;
    if (key.shiftKey) return;
    key.preventDefault();
    this.ask(this.question());
  }
}
