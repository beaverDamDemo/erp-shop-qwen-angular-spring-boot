import { HttpClient, type HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import type { AskResponse, AssistantStatus, Turn } from '../../core/api/assistant';
import { problemMessage } from '../../shared/problem';
import { PageOpener } from './page-opener';

export interface ChatMessage {
  role: 'user' | 'assistant';
  text: string;
  response?: AskResponse;
  error?: boolean;
}

/**
 * The assistant conversation. Lives at app level, so the chat and the open/closed state
 * stay while the user clicks through to the records it found.
 */
@Injectable({ providedIn: 'root' })
export class AssistantService {
  private readonly http = inject(HttpClient);
  private readonly pages = inject(PageOpener);

  readonly open = signal(false);
  readonly messages = signal<ChatMessage[]>([]);
  readonly busy = signal(false);
  readonly status = signal<AssistantStatus | null>(null);

  toggle(): void {
    this.open.update((open) => !open);
    if (this.open()) this.refreshStatus();
  }

  refreshStatus(): void {
    this.http.get<AssistantStatus>('/api/assistant/status').subscribe({
      next: (status) => this.status.set(status),
      error: () => this.status.set(null),
    });
  }

  ask(question: string): void {
    const text = question.trim();
    if (!text || this.busy()) return;
    const history: Turn[] = this.messages()
      .filter((m) => !m.error)
      .map((m) => ({ role: m.role, content: m.text }));
    this.messages.update((list) => [...list, { role: 'user', text }]);
    this.busy.set(true);
    this.http.post<AskResponse>('/api/assistant/ask', { question: text, history }).subscribe({
      next: (response) => {
        this.messages.update((list) => [...list, { role: 'assistant', text: response.answer, response }]);
        this.busy.set(false);
        if (response.navigation) this.pages.open(response.navigation);
      },
      error: (error: HttpErrorResponse) => {
        const message = problemMessage(error, 'The assistant could not answer. Please try again.');
        this.messages.update((list) => [...list, { role: 'assistant', text: message, error: true }]);
        this.busy.set(false);
        this.refreshStatus();
      },
    });
  }

  clear(): void {
    if (!this.busy()) this.messages.set([]);
  }
}
