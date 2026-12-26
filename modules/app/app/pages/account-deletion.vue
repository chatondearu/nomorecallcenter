<script setup lang="ts">
// The web deletion URL given to Google Play: server-rendered, readable without sign-in.
useHead({
  title: 'Supprimer son compte / Delete your account · nomorecallcenter',
})

const contact = 'contact@neomatix.ltd'
const h2 = 'text-headline-md'
const h3 = 'text-title-md mt-md'
</script>

<template>
  <div class="site min-h-dvh bg-system-background text-system-on-background">
    <header class="mx-auto max-w-3xl w-full flex flex-wrap items-center justify-between gap-sm px-md py-md">
      <a href="/" class="flex" translate="no">
        <BrandLogo />
      </a>
      <nav class="flex gap-md" aria-label="Langue / Language">
        <a class="site-link" href="#fr" lang="fr">Français</a>
        <a class="site-link" href="#en" lang="en">English</a>
      </nav>
    </header>

    <main class="mx-auto max-w-3xl w-full flex flex-col gap-xl px-md py-lg">
      <h1 class="text-headline-lg">
        <span lang="fr">Supprimer son compte</span> / <span lang="en">Delete your account</span>
      </h1>

      <article id="fr" lang="fr" class="flex flex-col gap-sm scroll-mt-lg">
        <h2 :class="h2">
          Supprimer un compte nomorecallcenter
        </h2>
        <p>
          Application Android <span translate="no">nomorecallcenter</span>, développée par Neo Matix Limited.
          Un compte n’existe que sur le serveur auquel vous avez connecté l’application, l’«&nbsp;instance&nbsp;»&nbsp;: c’est là qu’il se supprime.
          Il n’est pas nécessaire de réinstaller l’application.
        </p>

        <h3 :class="h3">
          Comment faire
        </h3>
        <ol class="list-decimal pl-lg">
          <li>Ouvrez <code>&lt;adresse de votre instance&gt;/compte</code> dans un navigateur, ou, dans l’application, Paramètres puis «&nbsp;Mon compte et mes données&nbsp;».</li>
          <li>Connectez-vous. Vous pouvez d’abord télécharger vos données.</li>
          <li>Confirmez la suppression avec votre mot de passe.</li>
        </ol>
        <p>
          Sans accès à cette page ou à votre compte, adressez-vous à la personne qui exploite votre instance (en général celle qui vous a invité).
          Pour une question sur l’application&nbsp;: <a class="site-link" :href="`mailto:${contact}`">{{ contact }}</a>.
        </p>

        <h3 :class="h3">
          Délai
        </h3>
        <p>Chaque instance choisit l’un des deux modes&nbsp;:</p>
        <ul class="list-disc pl-lg">
          <li><strong>Sur demande</strong> (par défaut)&nbsp;: l’administrateur de l’instance traite la demande sous un mois (RGPD, article 12(3)). D’ici là le compte fonctionne et enregistre toujours les appels&nbsp;: déconnectez-vous dans l’application pour arrêter.</li>
          <li><strong>Immédiat</strong>&nbsp;: le compte est supprimé dès la confirmation.</li>
        </ul>
        <p>Le compte administrateur ne se supprime pas&nbsp;: pour tout effacer, il faut supprimer l’instance elle-même.</p>

        <h3 :class="h3">
          Données supprimées et conservées
        </h3>
        <DeletionScope lang="fr" />
        <p><a class="site-link" href="/privacy#fr">Politique de confidentialité</a></p>
        <p><a class="site-link" href="/terms#fr">Conditions d’utilisation</a></p>
      </article>

      <article id="en" lang="en" class="flex flex-col gap-sm border-t border-system-outline-variant pt-xl scroll-mt-lg">
        <h2 :class="h2">
          Delete a nomorecallcenter account
        </h2>
        <p>
          <span translate="no">nomorecallcenter</span> Android app, developed by Neo Matix Limited.
          An account only exists on the server you connected the app to, the “instance”: that is where you delete it.
          You do not need to reinstall the app.
        </p>

        <h3 :class="h3">
          How to
        </h3>
        <ol class="list-decimal pl-lg">
          <li>Open <code>&lt;your instance address&gt;/compte</code> in a browser, or, in the app, Settings then “Mon compte et mes données” (My account and data).</li>
          <li>Sign in. You can download your data first.</li>
          <li>Confirm the deletion with your password.</li>
        </ol>
        <p>
          If you cannot reach that page or your account, ask the person who runs your instance (usually the one who invited you).
          For a question about the app: <a class="site-link" :href="`mailto:${contact}`">{{ contact }}</a>.
        </p>

        <h3 :class="h3">
          Time frame
        </h3>
        <p>Each instance chooses one of two modes:</p>
        <ul class="list-disc pl-lg">
          <li><strong>On request</strong> (default): the instance administrator processes the request within one month (GDPR Article 12(3)). Until then the account keeps working and recording calls: sign out in the app to stop.</li>
          <li><strong>Immediate</strong>: the account is deleted as soon as you confirm.</li>
        </ul>
        <p>The administrator account cannot be deleted: to erase everything, the instance itself has to be removed.</p>

        <h3 :class="h3">
          Deleted and kept data
        </h3>
        <DeletionScope lang="en" />
        <p><a class="site-link" href="/privacy#en">Privacy policy</a></p>
        <p><a class="site-link" href="/terms#en">Terms of service</a></p>
      </article>
    </main>
  </div>
</template>
