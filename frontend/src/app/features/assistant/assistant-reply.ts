import { Component, computed, inject, input } from '@angular/core';
import { MatExpansionModule } from '@angular/material/expansion';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { type AskResponse, ENTITY_ICONS, entityLink, type ToolStep } from '../../core/api/assistant';
import { formatEur } from '../../shared/format';
import { PageOpener } from './page-opener';

const TOOL_LABELS: Record<string, string> = {
  findProducts: 'Product search',
  findSales: 'Sales search',
  findProductsUsingComponent: 'Which products use a part',
  runSql: 'SQL query (read-only login)',
  openPage: 'Open a page with filters',
};

const MAX_TABLE_ROWS = 15;

/** One assistant answer: the text, the records found as links, and how it got there. */
@Component({
  selector: 'app-assistant-reply',
  imports: [RouterLink, MatIconModule, MatExpansionModule],
  template: `
    <p class="answer">
      @for (part of answerParts(); track $index) {
        @if (part.bold) {
          <strong>{{ part.text }}</strong>
        } @else {
          {{ part.text }}
        }
      }
    </p>

    @if (response().navigation; as nav) {
      <button type="button" class="opened" (click)="pages.open(nav)" title="Open this page again">
        <mat-icon>open_in_browser</mat-icon>
        <span class="opened-text">
          <span class="opened-label">Opened</span>
          <span class="opened-page">{{ nav.label }}</span>
        </span>
      </button>
    }

    @if (response().results.length) {
      <div class="results" role="list" aria-label="Records found">
        @for (item of response().results; track item.type + item.id) {
          <div class="result" role="listitem">
            <a class="result-main" [routerLink]="link(item.type, item.id)">
              <mat-icon class="type-icon">{{ icons[item.type] }}</mat-icon>
              <span class="result-text">
                <span class="result-title">{{ item.title }}</span>
                @if (item.subtitle) {
                  <span class="result-subtitle">{{ item.subtitle }}</span>
                }
              </span>
            </a>
            @if (item.related.length) {
              <div class="related">
                @for (ref of item.related; track ref.type + ref.id) {
                  <a class="related-link" [routerLink]="link(ref.type, ref.id)" [title]="ref.label">
                    <mat-icon>{{ icons[ref.type] }}</mat-icon>{{ ref.label }}
                  </a>
                }
              </div>
            }
          </div>
        }
      </div>
      @if (response().results.length > 1) {
        <div class="count">{{ response().results.length }} records found</div>
      }
    }

    @if (table(); as t) {
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              @for (column of t.columns; track column) {
                <th>{{ heading(column) }}</th>
              }
            </tr>
          </thead>
          <tbody>
            @for (row of t.rows; track $index) {
              <tr>
                @for (cell of row; track $index) {
                  <td [class.num]="isNumber(cell)">{{ cellText(t.columns[$index], cell) }}</td>
                }
              </tr>
            }
          </tbody>
        </table>
      </div>
      @if (t.hidden > 0) {
        <div class="count">{{ t.hidden }} more rows not shown</div>
      }
    }

    <mat-expansion-panel class="trace">
      <mat-expansion-panel-header>
        <mat-panel-title>
          <mat-icon>build</mat-icon>
          How I found this
        </mat-panel-title>
        <mat-panel-description>
          {{ response().steps.length }} {{ response().steps.length === 1 ? 'step' : 'steps' }} ·
          {{ seconds() }} s
        </mat-panel-description>
      </mat-expansion-panel-header>
      @for (step of response().steps; track $index) {
        <div class="step" [class.failed]="step.error">
          <div class="step-title">
            <span class="step-no">{{ $index + 1 }}</span>
            {{ toolLabel(step.tool) }}
            <code class="tool-name">{{ step.tool }}</code>
          </div>
          @if (argumentList(step).length) {
            <div class="args">
              @for (arg of argumentList(step); track arg.key) {
                <span class="arg"><span class="arg-key">{{ arg.key }}</span> {{ arg.value }}</span>
              }
            </div>
          }
          @if (step.sql) {
            <pre class="sql">{{ step.sql }}</pre>
          }
          <div class="step-result">
            @if (step.error) {
              <mat-icon>error</mat-icon> {{ step.error }}
            } @else if (step.tool === 'openPage') {
              Page opened
            } @else {
              {{ step.rowCount }} {{ step.rowCount === 1 ? 'row' : 'rows' }}
            }
          </div>
        </div>
      } @empty {
        <div class="step-result">Answered without looking anything up.</div>
      }
      <div class="model">Model: {{ response().model }} (local, via Ollama)</div>
    </mat-expansion-panel>
  `,
  styles: `
    :host { display: block; }
    .answer { margin: 0 0 10px; white-space: pre-line; line-height: 1.45; }
    .opened {
      display: flex; gap: 10px; align-items: center; width: 100%; margin-bottom: 8px; padding: 8px 10px;
      border: 1px solid var(--mat-sys-primary); border-radius: 8px; cursor: pointer; text-align: left;
      background: var(--mat-sys-primary-container); color: var(--mat-sys-on-primary-container); font: inherit;
    }
    .opened:hover, .opened:focus-visible { background: var(--mat-sys-surface-container-high); }
    .opened mat-icon { flex: none; color: var(--mat-sys-primary); }
    .opened-text { display: flex; flex-direction: column; min-width: 0; }
    .opened-label { font: var(--mat-sys-label-small); color: var(--mat-sys-on-surface-variant); }
    .opened-page { font-weight: 500; }
    .results { display: flex; flex-direction: column; gap: 6px; }
    .result {
      border: 1px solid var(--mat-sys-outline-variant);
      border-radius: 8px;
      background: var(--mat-sys-surface);
    }
    .result-main {
      display: flex; gap: 10px; align-items: flex-start; padding: 8px 10px;
      text-decoration: none; color: inherit; border-radius: 8px;
    }
    .result-main:hover, .result-main:focus-visible { background: var(--mat-sys-surface-container-high); }
    .type-icon { color: var(--mat-sys-primary); flex: none; font-size: 20px; width: 20px; height: 20px; margin-top: 1px; }
    .result-text { display: flex; flex-direction: column; min-width: 0; }
    .result-title { font-weight: 500; color: var(--mat-sys-primary); }
    .result-subtitle { font: var(--mat-sys-body-small); color: var(--mat-sys-on-surface-variant); }
    .related { display: flex; flex-wrap: wrap; gap: 4px 12px; padding: 0 10px 8px 40px; }
    .related-link {
      display: inline-flex; align-items: center; gap: 3px; max-width: 100%;
      font: var(--mat-sys-body-small); color: var(--mat-sys-primary); text-decoration: none;
      white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
    }
    .related-link:hover { text-decoration: underline; }
    .related-link mat-icon { font-size: 15px; width: 15px; height: 15px; flex: none; }
    .count { font: var(--mat-sys-body-small); color: var(--mat-sys-on-surface-variant); margin-top: 4px; }
    .table-wrap { overflow-x: auto; border: 1px solid var(--mat-sys-outline-variant); border-radius: 8px; }
    table { border-collapse: collapse; width: 100%; font: var(--mat-sys-body-small); background: var(--mat-sys-surface); }
    th, td { padding: 5px 8px; text-align: left; border-bottom: 1px solid var(--mat-sys-outline-variant); }
    th { font-weight: 500; color: var(--mat-sys-on-surface-variant); }
    tr:last-child td { border-bottom: none; }
    td.num { text-align: right; font-variant-numeric: tabular-nums; white-space: nowrap; }
    .trace { margin-top: 10px; box-shadow: none !important; border: 1px solid var(--mat-sys-outline-variant); }
    .trace mat-panel-title { display: flex; align-items: center; gap: 6px; font: var(--mat-sys-label-large); flex: none; white-space: nowrap; }
    .trace mat-panel-title mat-icon { font-size: 18px; width: 18px; height: 18px; }
    .trace mat-panel-description { font: var(--mat-sys-body-small); justify-content: flex-end; }
    .step { padding: 6px 0 8px; border-bottom: 1px dashed var(--mat-sys-outline-variant); }
    .step-title { display: flex; align-items: center; gap: 6px; font-weight: 500; flex-wrap: wrap; }
    .step-no {
      display: inline-grid; place-items: center; width: 18px; height: 18px; border-radius: 50%;
      background: var(--mat-sys-primary); color: var(--mat-sys-on-primary); font: var(--mat-sys-label-small);
    }
    .tool-name { font: var(--mat-sys-body-small); font-family: monospace; color: var(--mat-sys-on-surface-variant); }
    .args { display: flex; flex-wrap: wrap; gap: 4px; margin: 6px 0 0 24px; }
    .arg {
      font: var(--mat-sys-body-small); background: var(--mat-sys-surface-container-high);
      border-radius: 6px; padding: 2px 6px;
    }
    .arg-key { color: var(--mat-sys-on-surface-variant); }
    .sql {
      margin: 6px 0 0 24px; padding: 8px; border-radius: 6px; white-space: pre-wrap; word-break: break-word;
      background: var(--mat-sys-surface-container-high); font: 12px/1.4 monospace;
    }
    .step-result {
      display: flex; align-items: center; gap: 4px; margin: 4px 0 0 24px;
      font: var(--mat-sys-body-small); color: var(--mat-sys-on-surface-variant);
    }
    .failed .step-result { color: var(--mat-sys-error); }
    .step-result mat-icon { font-size: 16px; width: 16px; height: 16px; }
    .model { margin-top: 8px; font: var(--mat-sys-body-small); color: var(--mat-sys-on-surface-variant); }
  `,
})
export class AssistantReply {
  readonly response = input.required<AskResponse>();

  protected readonly pages = inject(PageOpener);
  protected readonly icons = ENTITY_ICONS;
  protected readonly link = entityLink;

  /** "**Kestrel Forge**" in the model's text becomes bold; everything else stays plain text. */
  protected readonly answerParts = computed(() =>
    this.response()
      .answer.split('**')
      .map((text, i) => ({ text, bold: i % 2 === 1 }))
      .filter((part) => part.text),
  );

  protected readonly table = computed(() => {
    const table = this.response().table;
    if (!table) return null;
    return {
      columns: table.columns,
      rows: table.rows.slice(0, MAX_TABLE_ROWS),
      hidden: Math.max(0, table.rows.length - MAX_TABLE_ROWS),
    };
  });

  protected readonly seconds = computed(() => (this.response().durationMs / 1000).toFixed(1));

  protected toolLabel(tool: string): string {
    return TOOL_LABELS[tool] ?? tool;
  }

  protected argumentList(step: ToolStep): { key: string; value: string }[] {
    return Object.entries(step.arguments).map(([key, value]) => ({
      key: key.replace(/([A-Z])/g, ' $1').toLowerCase(),
      value: String(value),
    }));
  }

  protected heading(column: string): string {
    const text = column.replace(/_/g, ' ');
    return text.charAt(0).toUpperCase() + text.slice(1);
  }

  protected isNumber(value: unknown): boolean {
    return typeof value === 'number';
  }

  /** Money columns as EUR, other values as they are. */
  protected cellText(column: string, value: unknown): string {
    if (value == null) return '–';
    if (typeof value === 'number' && /total|spent|revenue|amount|price|cost|gross|net|vat|eur|value/i.test(column)) {
      return formatEur(value);
    }
    return String(value);
  }
}
