import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  OnInit,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { NgIcon } from '@ng-icons/core';
import { finalize } from 'rxjs';
import { apiErrorMessage } from '../../core/http/api-error';
import { ChatMessage, PendingAction } from '../../core/models/assistant.model';
import { AssistantService } from '../../core/services/assistant.service';
import { AppStatusService } from '../../core/status/app-status.service';
import { Card } from '../../shared/ui/card/card';
import { EmptyState } from '../../shared/ui/empty-state/empty-state';
import { PageHeader } from '../../shared/ui/page-header/page-header';
import { Spinner } from '../../shared/ui/spinner/spinner';
import { formatCurrency, formatDate } from '../../shared/utils/format';

interface SpeechRecognitionAlternativeLike {
  transcript: string;
}

interface SpeechRecognitionResultLike {
  0: SpeechRecognitionAlternativeLike;
  isFinal: boolean;
}

interface SpeechRecognitionEventLike {
  results: ArrayLike<SpeechRecognitionResultLike>;
}

interface SpeechRecognitionLike {
  lang: string;
  continuous: boolean;
  interimResults: boolean;
  onresult: ((event: SpeechRecognitionEventLike) => void) | null;
  onerror: ((event: { error?: string }) => void) | null;
  onend: (() => void) | null;
  start(): void;
  stop(): void;
  abort(): void;
}

type SpeechRecognitionCtor = new () => SpeechRecognitionLike;

function getSpeechRecognitionCtor(): SpeechRecognitionCtor | null {
  const win = window as unknown as {
    SpeechRecognition?: SpeechRecognitionCtor;
    webkitSpeechRecognition?: SpeechRecognitionCtor;
  };
  return win.SpeechRecognition ?? win.webkitSpeechRecognition ?? null;
}

@Component({
  selector: 'app-assistant',
  imports: [PageHeader, Card, EmptyState, Spinner, NgIcon, ReactiveFormsModule, DatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './assistant.html',
  styleUrl: './assistant.scss',
})
export class Assistant implements OnInit {
  private readonly assistantService = inject(AssistantService);
  private readonly status = inject(AppStatusService);
  private readonly destroyRef = inject(DestroyRef);

  private readonly messagesRef = viewChild<ElementRef<HTMLElement>>('messagesPanel');
  private recognition: SpeechRecognitionLike | null = null;
  private historyRequestId = 0;

  protected readonly sessionId = signal(this.resolveSessionId());
  protected readonly messages = signal<ChatMessage[]>([]);
  protected readonly loadingHistory = signal(false);
  protected readonly sending = signal(false);
  protected readonly confirming = signal(false);
  protected readonly cancelling = signal(false);
  protected readonly clearing = signal(false);
  protected readonly listening = signal(false);
  protected readonly speakReplies = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly voiceError = signal<string | null>(null);
  protected readonly pendingAction = signal<PendingAction | null>(null);

  protected readonly messageControl = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.maxLength(500)],
  });

  protected readonly suggestions = [
    'Registre uma despesa de 85 reais com alimentação.',
    'Quanto gastei neste mês?',
    'Quais foram minhas maiores despesas?',
    'Mostre minhas receitas dos últimos três meses.',
    'Qual é meu saldo atual?',
  ];

  protected readonly canSend = computed(
    () => !this.sending() && !this.loadingHistory() && this.messageControl.value.trim().length > 0,
  );

  protected readonly speechSupported = computed(() => getSpeechRecognitionCtor() !== null);
  protected readonly speechSynthesisSupported = computed(
    () => typeof window !== 'undefined' && 'speechSynthesis' in window,
  );

  ngOnInit(): void {
    this.status.setSessionId(this.sessionId());
    this.loadHistory();
  }

  protected loadHistory(): void {
    const requestId = ++this.historyRequestId;
    this.loadingHistory.set(true);
    this.error.set(null);
    this.status.setStatus('Carregando histórico...');

    this.assistantService
      .getHistory(this.sessionId())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (messages) => {
          if (requestId !== this.historyRequestId) return;
          this.messages.set(messages);
          this.loadingHistory.set(false);
          this.status.reset();
          this.scrollToBottom();
        },
        error: (error: unknown) => {
          if (requestId !== this.historyRequestId) return;
          this.loadingHistory.set(false);
          this.error.set(apiErrorMessage(error));
          this.status.reset();
        },
      });
  }

  protected sendSuggestion(text: string): void {
    this.messageControl.setValue(text);
    this.sendMessage();
  }

  protected sendMessage(): void {
    const text = this.messageControl.value.trim();
    if (!text || this.sending()) {
      return;
    }

    const userMessage = this.localMessage('USER', text);
    this.messages.update((messages) => [...messages, userMessage]);
    this.messageControl.setValue('');
    this.error.set(null);
    this.sending.set(true);
    this.status.setStatus('Assistente pensando...');
    this.scrollToBottom();

    this.assistantService
      .sendMessage(this.sessionId(), text)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          this.sending.set(false);
          this.status.reset();
        }),
      )
      .subscribe({
        next: (reply) => {
          this.sessionId.set(reply.sessionId);
          this.status.setSessionId(reply.sessionId);
          this.persistSessionId(reply.sessionId);
          this.messages.update((messages) => [
            ...messages,
            this.localMessage('ASSISTANT', reply.reply),
          ]);
          this.pendingAction.set(reply.pendingAction);
          this.speak(reply.reply);
          this.scrollToBottom();
        },
        error: (error: unknown) => {
          this.error.set(apiErrorMessage(error));
          this.messages.update((messages) => [
            ...messages,
            this.localMessage('ASSISTANT', 'Não consegui responder agora. Tente novamente.'),
          ]);
          this.scrollToBottom();
        },
      });
  }

  protected confirmPendingAction(): void {
    const action = this.pendingAction();
    if (!action || this.confirming()) return;

    this.confirming.set(true);
    this.error.set(null);
    this.status.setStatus('Confirmando operação...');

    this.assistantService
      .confirmAction(action.id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          this.confirming.set(false);
          this.status.reset();
        }),
      )
      .subscribe({
        next: (result) => {
          this.pendingAction.set(null);
          this.messages.update((messages) => [
            ...messages,
            this.localMessage('ASSISTANT', result.message || 'Operação confirmada com sucesso.'),
          ]);
          this.speak(result.message);
          this.scrollToBottom();
        },
        error: (error: unknown) => {
          const message = apiErrorMessage(error);
          this.error.set(message);
          if (
            message.toLowerCase().includes('expirada') ||
            message.toLowerCase().includes('processada')
          ) {
            this.pendingAction.set(null);
          }
        },
      });
  }

  protected cancelPendingAction(): void {
    const action = this.pendingAction();
    if (!action || this.cancelling()) return;

    this.cancelling.set(true);
    this.error.set(null);
    this.status.setStatus('Cancelando operação...');

    this.assistantService
      .cancelAction(action.id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          this.cancelling.set(false);
          this.status.reset();
        }),
      )
      .subscribe({
        next: () => {
          this.pendingAction.set(null);
          this.messages.update((messages) => [
            ...messages,
            this.localMessage('ASSISTANT', 'Tudo bem, a operação foi cancelada.'),
          ]);
          this.scrollToBottom();
        },
        error: (error: unknown) => {
          const message = apiErrorMessage(error);
          this.error.set(message);
          if (
            message.toLowerCase().includes('expirada') ||
            message.toLowerCase().includes('processada')
          ) {
            this.pendingAction.set(null);
          }
        },
      });
  }

  protected clearSession(): void {
    if (this.clearing()) return;
    const confirmed = window.confirm('Limpar o histórico desta sessão?');
    if (!confirmed) return;

    this.clearing.set(true);
    this.error.set(null);
    this.status.setStatus('Limpando sessão...');

    this.assistantService
      .clearSession(this.sessionId())
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          this.clearing.set(false);
          this.status.reset();
        }),
      )
      .subscribe({
        next: () => {
          this.messages.set([]);
          this.pendingAction.set(null);
          this.messageControl.setValue('');
          this.stopListening();
        },
        error: (error: unknown) => {
          this.error.set(apiErrorMessage(error));
        },
      });
  }

  protected toggleListening(): void {
    if (this.listening()) {
      this.stopListening();
      return;
    }
    this.startListening();
  }

  protected toggleSpeakReplies(): void {
    this.speakReplies.update((value) => !value);
    if (!this.speakReplies()) {
      this.stopSpeaking();
    }
  }

  protected formatAmount(action: PendingAction): string {
    return formatCurrency(action.preview.amount, action.preview.currency);
  }

  protected formatActionDate(action: PendingAction): string {
    return formatDate(action.preview.transactionDate);
  }

  protected actionTypeLabel(action: PendingAction): string {
    return action.preview.type === 'INCOME' ? 'Receita' : 'Despesa';
  }

  protected trackMessage(_index: number, message: ChatMessage): string {
    return message.id;
  }

  private startListening(): void {
    const Ctor = getSpeechRecognitionCtor();
    if (!Ctor) {
      this.voiceError.set('Reconhecimento de voz não é suportado neste navegador.');
      return;
    }

    this.voiceError.set(null);
    this.stopSpeaking();
    const recognition = new Ctor();
    recognition.lang = 'pt-BR';
    recognition.continuous = false;
    recognition.interimResults = true;
    recognition.onresult = (event) => {
      const parts: string[] = [];
      for (const result of Array.from(event.results)) {
        parts.push(result[0].transcript);
      }
      const text = parts.join(' ').trim();
      this.messageControl.setValue(text);
      const last = event.results[event.results.length - 1];
      if (last?.isFinal && text) {
        this.listening.set(false);
        this.sendMessage();
      }
    };
    recognition.onerror = (event) => {
      this.listening.set(false);
      if (event.error && event.error !== 'aborted') {
        this.voiceError.set(
          'Não foi possível capturar o áudio. Verifique o microfone e tente novamente.',
        );
      }
    };
    recognition.onend = () => {
      this.listening.set(false);
      this.recognition = null;
    };

    this.recognition = recognition;
    this.listening.set(true);
    recognition.start();
  }

  private stopListening(): void {
    this.recognition?.abort();
    this.recognition = null;
    this.listening.set(false);
  }

  private speak(text: string): void {
    if (!this.speakReplies() || !text.trim() || !this.speechSynthesisSupported()) {
      return;
    }
    this.stopSpeaking();
    const utterance = new SpeechSynthesisUtterance(text);
    utterance.lang = 'pt-BR';
    window.speechSynthesis.speak(utterance);
  }

  private stopSpeaking(): void {
    if (this.speechSynthesisSupported()) {
      window.speechSynthesis.cancel();
    }
  }

  private localMessage(role: ChatMessage['role'], content: string): ChatMessage {
    return {
      id: this.randomId(),
      role,
      content,
      createdAt: new Date().toISOString(),
    };
  }

  private scrollToBottom(): void {
    queueMicrotask(() => {
      const panel = this.messagesRef()?.nativeElement;
      if (panel) {
        panel.scrollTop = panel.scrollHeight;
      }
    });
  }

  private randomId(): string {
    if (typeof crypto !== 'undefined' && 'randomUUID' in crypto) {
      return crypto.randomUUID();
    }
    return `msg-${Math.random().toString(36).slice(2)}-${Date.now()}`;
  }

  private resolveSessionId(): string {
    try {
      return localStorage.getItem('finance-voice.sessionId') || 'default';
    } catch {
      return 'default';
    }
  }

  private persistSessionId(sessionId: string): void {
    try {
      localStorage.setItem('finance-voice.sessionId', sessionId);
    } catch {
      // ignore storage failures
    }
  }
}
