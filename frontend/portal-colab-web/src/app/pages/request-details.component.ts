import { Component, input } from '@angular/core';
import { DatePipe } from '@angular/common';
import { PortalRequest, requestStatuses, requestTypes } from '../core/request-api.service';

@Component({
  selector:'app-request-details',
  imports:[DatePipe],
  template:`
    @let item = request();
    <dl class="details">
      <dt>Tipo</dt><dd>{{types[item.type]}}</dd>
      <dt>Situação</dt><dd>{{statuses[item.status]}}</dd>
      <dt>Períodos</dt><dd>@for (period of item.periods; track $index) {
        <div>{{period.startDate | date:'dd/MM/yyyy'}} a {{period.endDate | date:'dd/MM/yyyy'}}</div>
      }</dd>
      <dt>Enviado em</dt><dd>{{item.submittedAt | date:'dd/MM/yyyy HH:mm'}}</dd>
      @if (item.justification) { <dt>Justificativa</dt><dd>{{item.justification}}</dd> }
      @if (item.reviewedAt) { <dt>Analisado em</dt><dd>{{item.reviewedAt | date:'dd/MM/yyyy HH:mm'}}</dd> }
      @if (item.opinion) { <dt>Parecer</dt><dd>{{item.opinion}}</dd> }
    </dl>
  `
})
export class RequestDetailsComponent {
  readonly request=input.required<PortalRequest>();
  readonly types=requestTypes;
  readonly statuses=requestStatuses;
}
