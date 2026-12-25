<script setup lang="ts">
// What a deletion removes and keeps, said the same way on `/compte` and `/account-deletion`.
// Keep it in step with `server/utils/account.ts` and the foreign keys of `@nmcc/db`.
defineProps<{ lang: 'fr' | 'en' }>()
</script>

<template>
  <div v-if="lang === 'fr'" lang="fr" class="flex flex-col gap-sm [&_ul]:list-disc [&_ul]:pl-lg">
    <p><strong>Ce qui est supprimé&nbsp;:</strong></p>
    <ul>
      <li>le compte (nom, adresse e-mail, mot de passe, rôle) et ses sessions&nbsp;;</li>
      <li>l’historique des appels et SMS envoyés à l’instance&nbsp;;</li>
      <li>vos règles personnelles et vos propositions à la liste partagée&nbsp;;</li>
      <li>votre adresse e-mail sur les invitations.</li>
    </ul>
    <p><strong>Ce qui est conservé&nbsp;:</strong></p>
    <ul>
      <li>la trace des numéros révélés par un administrateur (date, début du numéro, identifiant de l’événement, sans lien avec votre compte), 12 mois&nbsp;;</li>
      <li>les numéros ou préfixes déjà approuvés dans la liste partagée, sans référence à vous&nbsp;;</li>
      <li>les journaux techniques et les sauvegardes de l’exploitant de l’instance, selon sa propre durée de conservation.</li>
    </ul>
    <p>Le journal et les règles enregistrés sur votre téléphone y restent. Désinstaller l’application les efface.</p>
  </div>
  <div v-else lang="en" class="flex flex-col gap-sm [&_ul]:list-disc [&_ul]:pl-lg">
    <p><strong>What is deleted:</strong></p>
    <ul>
      <li>the account (name, e-mail address, password, role) and its sessions;</li>
      <li>the history of calls and SMS sent to the instance;</li>
      <li>your personal rules and your proposals to the shared list;</li>
      <li>your e-mail address on invitations.</li>
    </ul>
    <p><strong>What is kept:</strong></p>
    <ul>
      <li>the record of numbers revealed by an administrator (date, start of the number, event id, not linked to your account), for 12 months;</li>
      <li>numbers or prefixes already approved in the shared list, with no reference to you;</li>
      <li>the technical logs and backups of the instance operator, for their own retention period.</li>
    </ul>
    <p>The journal and rules stored on your phone stay there. Uninstalling the app deletes them.</p>
  </div>
</template>
